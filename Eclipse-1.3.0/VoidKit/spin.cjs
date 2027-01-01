const {build,pigment}=require('./models.cjs'),{pic,put,write}=require('./art.cjs'),{PNG}=require('pngjs')
const loot=process.argv.includes('--crate')
const W=1040,H=564,T=Math.PI*2
const faces=[[0,1,3,2],[5,4,6,7],[1,5,7,3],[4,0,2,6],[2,3,7,6],[0,4,5,1]]
function rot(p,t,axis='z',o=[0,0,0]){
 let a=axis==='x'?1:axis==='y'?2:0,b=(a+1)%3,u=p[a]-o[a],v=p[b]-o[b]
 p[a]=o[a]+u*Math.cos(t)-v*Math.sin(t)
 p[b]=o[b]+v*Math.cos(t)+u*Math.sin(t)
 return p
}
const models=[['helmet',9.7,10.75],['chestplate',8.4,9.3],['leggings',7.4,12.1],['boots',7,12.7],['sword',14,7.8],['mace',12.15,8.35],['pickaxe',10.2,8.1],['spear',9.5,5.01]]
const objects=(loot ? [['void_key',10,20],['singularity',8,27]] : models).map(([name,y,s],index)=>{
 let model=build(name)
 let boxes=model.map(el=>{
 let points=Array.from({length:8},(_,i)=>{
 let pt=el.from.map((v,k)=>(i&(1<<k))?el.to[k]:v)
 let r=el.rotation
 if(r)rot(pt,r.angle*T/360,r.axis,r.origin)
 return [pt[0]-8,pt[1]-y,pt[2]-8]
 })
 return [points,Object.values(el.faces).map(f=>Math.floor(f.uv[0]/2)+8*Math.floor(f.uv[1]/2))]
 })
 return {boxes,index,name,s}
})
const backdrop=pic(W,H)
for(let y=0;y<H;y++)for(let x=0;x<W;x++){
 let v=((x%260)-130)/130,u=(y%282-137)/135,l=Math.exp(-1.3*(v*v+u*u))
 if(loot){v=(x%520-260)/230;u=(y-275)/247;l=Math.exp(-1.3*(v*v+u*u))}
 let stars=(x*5437+y*2147+x*y*9)%2273===0?62:0
 let edge=(x%260===0&&x>0||y===282)?10:0
 if(loot)edge=x===520?14:0
 put(backdrop,x,y,[11+l*33+stars+edge,7+l*16+stars+edge,27+l*53+stars+edge])
}
function draw(t){
 let im=pic(W,H),buffer=im.data
 backdrop.data.copy(buffer)
 const depth=new Float32Array(W*H).fill(10000)
 function tri(a,b,c,r,g,bl){
  const xmin=Math.max(0,Math.floor(Math.min(a[0],b[0],c[0]))),xmax=Math.min(W-1,Math.ceil(Math.max(a[0],b[0],c[0])))
  const ymin=Math.max(0,Math.floor(Math.min(a[1],b[1],c[1]))),ymax=Math.min(H-1,Math.ceil(Math.max(a[1],b[1],c[1])))
  const bx=b[0]-a[0],by=b[1]-a[1],cx=c[0]-a[0],cy=c[1]-a[1],d=bx*cy-cx*by
  if(Math.abs(d)<.00001)return
  for(let y=ymin;y<=ymax;y++)for(let x=xmin;x<=xmax;x++){
   let x1=x-a[0],y1=y-a[1],u=(x1*cy-y1*cx)/d,v=(bx*y1-by*x1)/d
   if(u<-.00001||v<-.00001||u+v>1.00001)continue
   let z=a[2]+u*(b[2]-a[2])+v*(c[2]-a[2]),n=y*W+x
   if(depth[n]<=z)continue
   depth[n]=z;buffer[4*n]=r;buffer[4*n+1]=g;buffer[4*n+2]=bl
  }
 }
 for(let {index:i,s,boxes} of objects){
  let angle=T*t+.45,tilt=i<4?0:i===6?-.24:-.32
  let cx=130+i%4*260,cy=139+282*Math.floor(i/4)+3*Math.sin(TAU(t)+i*.35)
  if(loot){cx=260+520*i;cy=282+5*Math.sin(TAU(t)+i*.35);tilt=i===0?-.41:0;if(i===1)angle=0}
  for(let [points,channels] of boxes){
   let p=points.map(q=>{
     let [x,y,z]=rot(rot(rot(q.slice(),angle,'y'),-.215,'x'),tilt)
     return [cx+x*s,cy-y*s,z]})
   for(let j=0;j<6;j++){
    let [a,b,c,d]=faces[j].map(k=>p[k])
    let u=b.map((v,k)=>v-a[k]),v=d.map((l,k)=>l-a[k])
    let normal=[u[1]*v[2]-u[2]*v[1],u[2]*v[0]-u[0]*v[2],u[0]*v[1]-u[1]*v[0]]
    let len=Math.hypot(...normal)
    let L=channels[j]>=16?1.13:.88+Math.abs(.3*normal[0]+.37*normal[1]+.17*normal[2])/len
    let col=pigment(channels[j],t*64).map(l=>Math.min(255,l*L))
    tri(a,b,c,...col);tri(a,c,d,...col)
   }
  }
 }
 return im
}
function TAU(t){return Math.PI*2*t}
if(process.argv[2]==='video'){
 for(let i=0;i<128;i++){let frame=draw(i/128);require('fs').writeSync(1,frame.data)}
}else write(loot?'dist/Void-Crate.png':'dist/Void-3D.png',PNG.sync.write(draw(Number(process.argv[2]||0))))
