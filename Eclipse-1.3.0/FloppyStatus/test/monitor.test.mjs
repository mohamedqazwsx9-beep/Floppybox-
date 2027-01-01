import test from 'node:test'
import assert from 'node:assert/strict'
import {readFileSync} from 'node:fs'
import {createHmac} from 'node:crypto'
import worker,{Board,verify,card,publish,stateOf} from '../monitor/worker.mjs'
const key='a'.repeat(64), secret='https://discord.com/api/webhooks/12345678901234567/'+'x'.repeat(36)
const sample={time:122,online:true,players:4,capacity:50,tps:20,uptime:100,version:'1.21.11'}
const raw=JSON.stringify(sample).replace('"tps":20,','"tps":20.00,')
const sign=body=>createHmac('sha256',key).update(body).digest('hex')
const meta={id:'111112222233333444',channel_id:'1588337131682529383'}
test('Java reports verify in Web Crypto. Wrong key, edits, age and invalid data fail',async()=>{
 const mac=readFileSync('build/test-mac','utf8').trim()
 assert.deepEqual(await verify(raw,mac,key,122),sample)
 for (const [body,sig,k,t] of [[raw,mac,'b'.repeat(64),122],[raw+' ',mac,key,122],[raw,mac,key,45999],[raw,'',key,122]])
   assert.equal(await verify(body,sig,k,t),undefined)
 for(const change of [{name:'x'},{tps:55},{players:-1},{version:'@everyone'}]){
   let body=JSON.stringify({...sample,...change})
   assert.equal(await verify(body,sign(body),key,122),undefined)
 }
})
test('heartbeat endpoint, replay guard, one Discord post, hard outage, recovery, graceful stop and retry',async t=>{
 let now=1000000,alarm=0,mode='ok',calls=[]
 const store=new Map()
 const storage={get:k=>store.get(k),put:(k,v)=>store.set(k,v),delete:k=>store.delete(k),setAlarm:x=>alarm=x,deleteAlarm:()=>alarm=0}
 const board=new Board({storage,blockConcurrencyWhile:f=>f()},{DISCORD_WEBHOOK:secret})
 const env={STATUS_SECRET:key,DISCORD_WEBHOOK:secret,BOARDS:{idFromName:s=>s,get:()=>({fetch:(a,o)=>board.fetch(new Request(a,o))})}}
 t.mock.method(Date,'now',()=>now)
 t.mock.method(globalThis,'fetch',async(url,o)=>{
   calls.push({verb:o.method,body:o.body&&JSON.parse(o.body)})
   if(mode==='blocked')return new Response('',{status:429})
   if(mode==='deleted'&&o.method==='PATCH')return new Response('',{status:404})
   return Response.json(mode==='wrong'?{...meta,channel_id:'9'}:meta)
 })
 const send=async(online=true,ts=now)=>{
   const body=JSON.stringify({...sample,time:ts,online})
   return (await worker.fetch(new Request('https://monitor.example/heartbeat',{method:'POST',
     headers:{'X-Eclipse-Mac':sign(body),'Content-Length':String(body.length)},body}),env)).status
 }
 assert.equal(await send(),204)
 assert.equal(await send(),409)
 assert.equal(await send(true,now-1),409)
 await board.alarm()
 assert.equal(alarm,now+75000)
 assert.equal(calls.at(-1).verb,'POST')
 assert.deepEqual(calls.at(-1).body.allowed_mentions.parse,[])
 assert.equal(calls.at(-1).body.embeds[0].fields.length,5)
 now+=20000;await send();await board.alarm()
 assert.equal(calls.at(-1).verb,'PATCH')
 now=alarm;await board.alarm()
 assert.match(calls.at(-1).body.embeds[0].description,/Offline/)
 assert.equal(alarm,0)
 now+=5000;await send();await board.alarm()
 assert.match(calls.at(-1).body.embeds[0].description,/Online/)
 now+=5000;await send(false);await board.alarm()
 assert.match(calls.at(-1).body.embeds[0].description,/Stopped/)
 assert.equal(alarm,0)
 assert.equal(calls.filter(c=>c.verb==='POST').length,1)
 mode='blocked';now+=5000;await send();await board.alarm();assert.equal(alarm,now+60000)
 mode='deleted';now=alarm;await board.alarm();assert.equal(calls.at(-1).verb,'POST')
 mode='wrong';await assert.rejects(publish(secret,null,{}));assert.equal(calls.at(-1).verb,'GET')
 await assert.rejects(publish('https://example.net/',null,{}))
 assert.equal(stateOf({...sample,seen:now},now+74999),'Online')
 assert.equal(card({...sample,seen:now},now+75000).embeds[0].fields[1].value,'—')
})
