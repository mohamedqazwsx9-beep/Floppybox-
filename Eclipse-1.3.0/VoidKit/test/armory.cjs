// Manual input driver for the disposable Paper fixture, never points at a public server.
const mf=require(process.env.MINEFLAYER || '../../scratch/floppy-join/node_modules/mineflayer')
const p=mf.createBot({host:'127.0.0.1',port:25589,username:'GemQA',auth:'offline',version:'1.21.11',hideErrors:true})
const wait=ms=>new Promise(r=>setTimeout(r,ms))
p.on('messagestr',(m,t)=>{if(/Gem|Armory|Nightstep|needed|blocked|Eclipse|GEM|spawn|cooldown|swing|seconds|◆|✦|Shadowfang/i.test(m))console.log('>',m.substring(0,125))})
p.on('spawn',()=>console.log('spawn',p.entity.position))
p.on('error',e=>console.log(e.message))
p.on('end',e=>console.log('end',e))
p.on('windowOpen',w=>console.log(w.id,JSON.stringify(w.title).substring(0,100)))
let q=Promise.resolve()
require('readline').createInterface({input:process.stdin}).on('line',l=>{q=q.then(async()=>{
 for(const a of l.split('|')){
  if(a==='status') console.log('status',p.entity.position,p.health,p.heldItem?.name,p.inventory.items().length,p.currentWindow?.slots[33]?.name,p.currentWindow?.slots[11]?.name)
  else if(a==='quit'){p.quit();process.exit(0)}
  else if(a==='close'){if(p.currentWindow)p.closeWindow(p.currentWindow)}
  else if(a==='use'){await p.look(-Math.PI/2,0,true);p.setControlState('sneak',true);await wait(250);p.activateItem();await wait(280);p.deactivateItem();p.setControlState('sneak',false)}
  else if(a.startsWith('hand'))p.setQuickBarSlot(+a.slice(4))
  else if(a==='quick')await Promise.allSettled([p.clickWindow(11,0,0),p.clickWindow(11,0,0)])
  else if(a.startsWith('/'))p.chat(a)
  else if(a==='displays')console.log(Object.values(p.entities).filter(t=>t.name==='item_display').map(e=>[e.id,e.position]))
  else if(a==='board')console.log(p.scoreboard.sidebar?.items?.map(x=>x.displayName.toString()))
  else if(a==='shift')await p.clickWindow(11,0,1)
  else if(p.currentWindow)await p.clickWindow(+a,0,0)
  await wait(340)
 }
}).catch(e=>console.log('ERR',e.message))})

