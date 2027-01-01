// Disposable loopback server only. Run after reading the fixture setup in README.
const mf=require(process.env.MINEFLAYER || '../../scratch/floppy-join/node_modules/mineflayer');
const assert=require('node:assert/strict');
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
const b={};
for(const id of ['A','B','C']){
  const p=b[id]=mf.createBot({host:'127.0.0.1',port:25589,username:'BoxHit'+id,auth:'offline',version:'1.21.11',hideErrors:true});
  p.on('spawn',()=>console.log(id,'spawned'));
  p.on('messagestr',(m,t)=>{ if(m.includes('Obsidian Lock')||m.includes('COMBAT ENDED')||m.includes('Quitting now')||m.includes('Void')||m.includes('pet')||m.includes('level')||m.includes('Wolf'))console.log(id,m.slice(0,95)); });
  p.on('end',()=>console.log(id,'end'));
  p.on('error',e=>console.log(id,e.message));
}
const n=p=>Object.values(p.entities).filter(t=>t.name==='block_display'&&p.entity.position.distanceTo(t.position)<11).length;
const target=(p,q)=>p.players[q.username].entity;
async function hit(i,j,want=true){
  const p=b[i],q=b[j];
  const start=q.health;
  const t=target(p,q);
  let d=p.entity.position.distanceTo(t.position);
  await p.lookAt(t.position.offset(0,1.3,0),true);
  await sleep(100);
  p.attack(t);
  await sleep(530);
  const worked=q.health<start;
  console.log(i+'->'+j,'distance',d.toFixed(2),start,'to',q.health,'panels',n(b.A),worked?'HIT':'MISS');
  if(worked!==want)throw Error('wrong damage '+i+'->'+j);
}
async function run(before){
  assert.equal(b.A.heldItem?.name,'mace');
  assert.equal(n(b.A),0);
  await hit('A','B');
  b.A.activateItem();
  await sleep(520);
  assert.equal(n(b.A),before?6:12,'missing cage displays');
  await hit('A','B');
  await hit('B','A');
  await hit('C','A',!before);
  await hit('A','C',!before);
  assert.equal(n(b.A),before?6:12);
  await b.B.look(-Math.PI/2,0,true);
  b.B.setControlState('forward',true);
  await sleep(1200);
  b.B.setControlState('forward',false);
  console.log('boundary',b.B.entity.position);
  assert.ok(b.B.entity.position.x<=22.71);
  await sleep(2400);
  assert.equal(n(b.A),0);
  await hit('A','C');
  console.log('PASS',before?'baseline':'cross-wall');
}
async function arrows(){
  assert.equal(n(b.A),0);
  await hit('A','B');
  b.A.activateItem();
  await sleep(550);
  b.A.deactivateItem();
  for(const [i,j] of [['C','A'],['A','C']]){
    const p=b[i],q=b[j],start=q.health;
    assert.equal(n(b.A),12);
    await p.equip(p.inventory.items().find(t=>t.name==='bow'),'hand');
    await p.lookAt(target(p,q).position.offset(0,1.3,0),true);
    await sleep(200);
    p.activateItem();
    await sleep(1120);
    p.deactivateItem();
    await sleep(540);
    console.log('arrow',i+'->'+j,start,'to',q.health,'panels',n(b.A));
    assert.equal(n(b.A),12);
    assert.ok(q.health<start,'arrow missed '+i+'->'+j);
  }
  console.log('PASS cross-wall arrows');
}
let q=Promise.resolve();
require('readline').createInterface({input:process.stdin}).on('line',l=>{q=q.then(async()=>{
  if(l==='prepare'){for(const t of Object.values(b))t.setQuickBarSlot(0);await sleep(550);return;}
  if(l==='before'||l==='after')return run(l==='before');
  if(l==='arrows')return arrows();
  if(l==='cast'||l==='disconnect'){
    const a=b.A;
    assert.equal(n(a),0);
    await hit('A','B');
    a.activateItem();await sleep(600);a.deactivateItem();
    assert.equal(n(a),12);
    console.log('OPEN 12 panels');
    if(l==='disconnect'){
      b.B.quit();
      await sleep(900);
      assert.equal(n(a),0);
      console.log('PASS disconnect cleanup');
    }
    return;
  }
  if(l==='quit'){for(const p of Object.values(b))p.quit();setTimeout(()=>process.exit(0),1000);return;}
  if(l==='status'){for(let [id,p] of Object.entries(b))console.log(id,p.health,p.entity.position,p.heldItem?.name,n(p));return;}
  let [id,...args]=l.split(' ');
  if(args[0]==='sneak')b[id].setControlState('sneak',args[1]==='on');
  else b[id].chat(args.join(' '));
}).catch(e=>console.log('FAIL',e.message))});
