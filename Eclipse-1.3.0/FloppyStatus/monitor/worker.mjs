// The webhook lives exclusively in encrypted Worker configuration.
// The Minecraft server sends a signed aggregate report, never a list of players.
const channel = '1588337131682529383'
const expiry = 75000
const utf8 = new TextEncoder()
const reply = status => new Response(null,{status,headers:{'Cache-Control':'no-store'}})
const counter = n => Number.isSafeInteger(n) && n>=0 && n<=2147483647

export async function verify(body,mac,secret,now){
  if (!/^[0-9a-f]{64}$/.test(secret??'') || !/^[0-9a-f]{64}$/.test(mac??'')) return
  const key=await crypto.subtle.importKey('raw',utf8.encode(secret),{name:'HMAC',hash:'SHA-256'},false,['verify'])
  const bytes=Uint8Array.from(mac.match(/../g),h=>parseInt(h,16))
  if (!await crypto.subtle.verify('HMAC',key,bytes,utf8.encode(body))) return
  let s
  try {s=JSON.parse(body)} catch {return}
  if (!s || Object.keys(s).length!==7 || typeof s.online!=='boolean' ||
      !Number.isSafeInteger(s.time) || Math.abs(s.time-now)>45000 ||
      !counter(s.players)||!counter(s.capacity)||!counter(s.uptime)||
      !Number.isFinite(s.tps)||s.tps<0||s.tps>20||typeof s.version!=='string'||
      !/^[0-9a-zA-Z.+_-]{1,32}$/.test(s.version)) return
  return s
}

export function stateOf(s,now){
  return !s.online?'Stopped':now>=s.seen+expiry?'Offline · heartbeat lost':'Online'
}
export function card(s,now){
  const status=stateOf(s,now),live=status==='Online'
  const hours=Math.floor(s.uptime/3600), mins=Math.floor(s.uptime/60)%60
  const field=(name,value)=>({name,value,inline:true})
  return {allowed_mentions:{parse:[]},embeds:[{
    title:'✦  FloppyBox Eclipse',color:live?0x995BFA:0x715D85,
    description:(live?'🟢  ':'🔴  ')+'**'+status+'**',
    fields:[field('Players',live?s.players+' / '+s.capacity:'—'),
      field('TPS · 1 min',live?s.tps.toFixed(2):'—'),
      field(live?'Uptime':'Last uptime',hours+'h '+mins+'m'),
      field('Minecraft',s.version),field('Last report','<t:'+Math.floor(s.seen/1000)+':R>')],
    footer:{text:'Eclipse  /  BoxPvP  •  Paper'}
  }]}
}
export default {
  async fetch(req,env){
    if (new URL(req.url).pathname!=='/heartbeat'||req.method!=='POST')return reply(404)
    if (!env.STATUS_SECRET||!env.DISCORD_WEBHOOK)return reply(503)
    const mac=req.headers.get('X-Eclipse-Mac')
    const length=Number(req.headers.get('Content-Length'))
    if (!(length>0 && length<=512))return reply(413)
    const body=await req.text()
    const sample=await verify(body,mac,env.STATUS_SECRET,Date.now())
    if (!sample)return reply(401)
    const board=env.BOARDS.get(env.BOARDS.idFromName('eclipse'))
    return board.fetch('https://internal/report',{method:'POST',body:JSON.stringify(sample)})
  }
}
const idOK = id => typeof id==='string' && /^[0-9]{16,21}$/.test(id)
async function discord(url,method='GET',card){
  const response=await fetch(url,{method,headers:{'Content-Type':'application/json'},
    body:card&&JSON.stringify(card),redirect:'error',signal:AbortSignal.timeout(4500)})
  if (method==='PATCH' && response.status===404)return null
  if (!response.ok)throw Error('Discord unavailable')
  return response.json()
}
export async function publish(url,id,embed){
  if (!/^https:\/\/discord\.com\/api\/webhooks\/[0-9]{16,21}\/[A-Za-z0-9._-]{20,}$/.test(url))
    throw Error('Invalid webhook')
  const base=url.replace('/api/webhooks/','/api/v10/webhooks/')
  // Resolve the webhook's actual channel before sending or editing.
  if ((await discord(base)).channel_id!==channel)throw Error('Incorrect status channel')
  let result=idOK(id)?await discord(base+'/messages/'+id,'PATCH',embed):null
  if (!result)result=await discord(base+'?wait=true','POST',embed)
  if (result.channel_id!==channel||!idOK(result.id))throw Error('Unconfirmed delivery')
  return result.id
}

export class Board {
  constructor(ctx,env){this.ctx=ctx;this.db=ctx.storage;this.env=env}
  async fetch(req){
    const sample=await req.json()
    return this.ctx.blockConcurrencyWhile(async()=>{
      const old=await this.db.get('sample')
      if (old && sample.time<=old.time)return reply(409)
      sample.seen=Date.now()
      const retry=await this.db.get('retry')
      await this.db.put('sample',sample)
      await this.db.setAlarm(Math.max(Date.now()+100,retry||0))
      return reply(204)
    })
  }
  async alarm(){
    // Record a fallback deadline before contacting Discord so a crash here
    // cannot permanently strand the last "Online" message.
    const s=await this.db.get('sample')
    if (!s)return
    await this.db.setAlarm(Date.now()+60000)
    const status=stateOf(s,Date.now())
    const id=await this.db.get('message')
    let retry=0
    try {
      const confirmed=await publish(this.env.DISCORD_WEBHOOK,id,card(s,Date.now()))
      await this.db.put('message',confirmed)
      await this.db.delete('retry')
    } catch {
      console.warn('Eclipse status was not delivered. Check webhook, channel and rate limits.')
      retry=Date.now()+60000
      await this.db.put('retry',retry)
    }
    await this.ctx.blockConcurrencyWhile(async()=>{
      const latest=await this.db.get('sample')
      if (retry)await this.db.setAlarm(retry)
      else if (latest.time!==s.time)await this.db.setAlarm(Date.now()+100)
      else if (status==='Online')await this.db.setAlarm(Math.max(Date.now()+100,s.seen+expiry))
      else await this.db.deleteAlarm()
    })
  }
}
