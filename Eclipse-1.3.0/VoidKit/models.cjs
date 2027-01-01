// FloppyBox hard-surface models. Coordinates are centered on the grip/attachment.
const {pic,put,write,names}=require('./art.cjs'),{PNG}=require('pngjs')
const base='dist/fb_void/resourcepack/assets/fb_void/'
const data=(name,obj)=>write(base+name+'.json',JSON.stringify(obj))
const palette=['0a0818','16112b','241938','392454','543976','8151ad','a079df','d4b8ff',
 '4c2181','7a3dcc','b16fff','efd1ff','1c5277','198eae','50e8ed','e1ffff'].map(s=>s.match(/../g).map(h=>parseInt(h,16)))
function pigment(code,f){
 if(code<16)return palette[code]
 let ramp=code<32?[8,9,10,11,10,9,8]:[12,13,14,15,14,13,12]
 let t=((f+2*(code%16))%32)*6/32,i=Math.floor(t)
 return palette[ramp[i]].map((v,j)=>Math.round(v+(palette[ramp[i+1]][j]-v)*(t-i)))
}
const sheet=pic(32,32*32)
for(let f=0;f<32;f++)for(let id=0;id<48;id++)for(let i=0;i<4;i++)for(let j=0;j<4;j++)put(sheet,(id%8)*4+i,32*f+Math.floor(id/8)*4+j,pigment(id,f))
write(base+'textures/item/prism.png',PNG.sync.write(sheet))
write(base+'textures/item/prism.png.mcmeta',JSON.stringify({animation:{frametime:2,interpolate:true}}))
const faces=['north','south','east','west','up','down']
let parts=[]
const r=n=>Math.round(n*1000)/1000
function box(c,x,y,z,w,h,d,az=0,axis='z'){
 let center=[8+x,y,8+z].map(r),size=[w,h,d]
 let obj={from:center.map((v,k)=>r(v-size[k]/2)),to:center.map((v,k)=>r(v+size[k]/2)),faces:{}}
 for(let dir of faces){
 let n=c
 if(c>0&&c<=7)n=Math.max(0,Math.min(7,c+({up:1,west:-1,down:-1}[dir]||0)))
 let u=n%8*2,v=Math.floor(n/8)*2
 obj.faces[dir]={uv:[u+.35,v+.35,u+1.65,v+1.65],texture:'#skin'}
 }
 if(az)obj.rotation={angle:az,axis,origin:center}
 if(Math.min(...obj.from)<-16||Math.max(...obj.to)>32)throw Error(JSON.stringify(obj.from)+' '+JSON.stringify(obj.to))
 parts.push(obj)
}
function sides(cb){for(let s of [-1,1])cb(s)}
function core(x,y,z,size=1,phase=0){
 box(1,x,y,z,3.55*size,3.55*size,2.4*size,45)
 box(6,x,y,z,2.92*size,2.92*size,2.63*size,45)
 box(2,x,y,z,2.46*size,2.46*size,2.8*size,45)
 box(32+phase,x,y,z,1.66*size,1.66*size,3*size,45)
 box(15,x,y,z,.73*size,.73*size,3.17*size,45)
}
function grip(y0,y1,w=1.42){
 box(1,0,(y0+y1)/2,0,w,y1-y0,w)
 for(let y=y0+.3;y<y1;y+=1.3){
 box(3,0,y,0,w+.12,.52,w+.12)
 box(5,0,y+.25,0,w+.16,.12,w+.16)
 }
 for(let y of [y0,y1]){
 box(2,0,y,0,w+.65,.96,w+.65)
 box(6,0,y+.3,0,w+.88,.22,w+.88)
 box(21,0,y-.21,0,w+.7,.21,w+.7)
 }
 core(0,y0-1.05,0,.62,4)
}
function sword(){
 grip(2,10)
 // The spine, channels and cutting edges have independent depths.
 box(1,0,18,0,3.4,15.8,1.26)
 box(3,0,18,0,1.65,15.7,1.72)
 for(let j=0;j<14;j++)box(16+j,0,12.25+j,0,.62,1.01,1.84)
 sides(s=>{
 box(5,s*1.35,18.75,0,.67,13.4,1.38)
 box(7,s*1.87,18.55,0,.39,13.7,.58)
 box(6,s*1.05,27.1,0,.45,4.7,.67,s*22.5)
 box(3,s*.56,26.9,0,.95,3.55,.97,s*22.5)
 for(let j=0;j<3;j++){
 box(2,s*2.15,13.6+3*j,0,1,2.8,1.15,-s*22.5)
 box(18+j*3,s*2.23,14.4+j*3,0,.46,1.3,1.23,-s*22.5)
 }
 box(2,s*3.1,11,0,5.25,1.48,2.05,s*22.5)
 box(5,s*3.55,10.5,0,5.65,.42,2.33,s*22.5)
 box(4,s*5.25,12.63,0,1.05,3.27,1.71,-s*22.5)
 box(21,s*5.85,13.83,0,.58,1.73,1.14,-s*22.5)
 box(3,s*2.95,9.42,0,.92,3.08,1.29,s*45)
 })
 box(36,0,27,0,.38,3.16,1.12)
 core(0,10.88,0,1.24)
}
function mace(){
 grip(2,15,1.65)
 box(3,0,18,0,8.6,8.6,8.6)
 box(2,0,18,0,9.1,6.1,9.1)
 box(1,0,18,0,9.45,3.75,9.45)
 for(let y of [13.65,22.35]){
 box(5,0,y,0,9.18,.74,9.18)
 box(22,0,y+(y<18?.54:-.54),0,9.24,.32,9.24)
 }
 for(let s of [-1,1])for(let t of [-1,1]){
 box(2,s*4.54,18,t*4.54,1.5,10,1.5)
 for(let v of [-1,1]){
 box(4,4.9*s,18+4.5*v,4.9*t,2.2,2.26,2.2)
 box(6,5.38*s,18+5.68*v,5.38*t,1.4,1.11,1.4)
 box(v<0?27:18,5.63*s,18+6.46*v,5.63*t,.71,.65,.71)
 }
 }
 sides(s=>{
 for(let i=0;i<4;i++){
 let n=i*90*Math.PI/180+Math.PI/4
 box(16+i*4,2.26*Math.cos(n),18+2.26*Math.sin(n),s*4.85,3.59,.48,.42,i%2===0?-45:45)
 }
 for(let j=0;j<3;j++)box(22+j*3,4.97*s,18+(j-1)*1.76,0,.64,1.07,5.1-1.47*Math.abs(j-1))
 })
 core(0,18,0,1.5)
 // Front and back sockets are mounted on the two striking faces.
 sides(s=>{for(let [z,w,c] of [[4.97,3.1,1],[5.22,2.32,6],[5.47,1.93,2],[5.72,1.25,35],[5.92,.56,15]])box(c,0,18,z*s,w,w,.37,45)})
 box(1,0,22.88,0,5,.96,5,45,'y')
 box(36,0,23.5,0,3.2,.37,3.2,45,'y')
 box(7,0,24,0,1.8,.72,1.8,45,'y')
}
function pickaxe(){
 grip(1,17)
 box(3,0,18,0,5.4,4.2,3.22)
 box(5,0,20.36,0,3.8,.6,3.35)
 sides(s=>{
 for(let [x,y,w,ang,i] of [[3.5,18.62,4,0,1],[6.88,17.92,3.85,-22.5,2],[9.83,15.96,4.19,-45,3]]){
 let a=ang*Math.PI/180
 box(2,s*x,y,0,w,3.28-i*.25,3.06-i*.39,ang*s)
 box(5,s*(x-1.1*Math.sin(a)),y+1.1*Math.cos(a),0,w+.25,.59,2.96-i*.38,ang*s)
 box(7,s*(x-1.39*Math.sin(a)),y+1.39*Math.cos(a),0,w+.3,.23,1.25,ang*s)
 box(16+i*3,s*x,y,0,w,.44,3.24-i*.39,ang*s)
 }
 box(4,s*11.87,13.1,0,1.91,3.75,1.56,s*22.5)
 box(6,s*12.69,11.38,0,1.18,2.46,1.1,s*22.5)
 box(35,s*13.21,10.12,0,.68,1.66,.72,s*22.5)
 box(2,s*2.11,16.09,0,1.45,4.45,2.07,-s*45)
 })
 core(0,18,0,1.39,5)
}
function spear(){
 grip(-11,18,1.15)
 for(let i=0;i<7;i++)box(19+i,0,10+i,0,.31,1,1.48)
 box(2,0,22,0,1.86,8,1.83)
 sides(s=>{
 box(3,s*1.21,23,0,1.85,7,1.55)
 box(6,s*2.17,23.82,0,.49,6.35,.8)
 box(6,s*1.21,29,0,.68,5.27,.64,s*22.5)
 box(4,s*.79,27.31,0,1.12,4.16,1.1,s*22.5)
 box(2,s*3.41,21,0,1.39,6.31,1.42,-s*22.5)
 box(5,s*4.07,22,0,.55,5.2,1.55,-s*22.5)
 box(21,s*4.68,24.3,0,.52,1.66,1.27,-s*22.5)
 box(4,s*1.64,17.99,0,.77,4.05,1.22,-s*45)
 })
 for(let i=0;i<10;i++)box(32+i,0,19.5+i,0,.5,1.01,1.94)
 core(0,19.56,0,.93,6)
}
function horns(y){
 // A broken halo inlaid along the temples.
 sides(s=>{
  box(1,s*5.12,y-.46,0,.62,3.8,3.8,45,'x')
  box(5,s*5.49,y-.46,0,.36,3.16,3.16,45,'x')
  box(2,s*5.74,y-.46,0,.26,2.52,2.52,45,'x')
  box(39,s*5.91,y-.46,0,.25,1.35,1.35,45,'x')
  box(17,s*4.99,y-.62,3.05,.34,.33,3.66)
  box(4,s*4.86,y-2.38,1.8,.46,.54,4.15,-22.5,'x')
 })
 sides(s=>{
 box(2,4.7*s,y+3,0,1.93,2.4,4.44)
 box(6,5.3*s,y+3,0,.96,2.6,3)
 box(3,5.91*s,y+4.9,0,1.68,4.5,2.27,-22.5*s)
 box(5,6.6*s,y+7.13,0,1.14,2.41,1.46,0)
 box(20,6.6*s,y+7.81,0,1.19,.47,1.49)
 box(6,6.28*s,y+9.01,0,.68,2.53,.81,22.5*s)
 box(35,5.84*s,y+10.06,0,.45,.85,.56,22.5*s)
 })
}
function shoulder(y){
 sides(s=>{
  box(6,s*9.97,y-.11,0,.41,2.69,2.69,45,'x')
  box(1,s*10.24,y-.11,0,.44,2.17,2.17,45,'x')
  box(35,s*10.56,y-.11,0,.31,1.17,1.17,45,'x')
 })
 sides(s=>{
 box(2,6.45*s,y+.52,0,5.94,2.56,6.8)
 box(4,6.9*s,y+1.79,0,5.4,.74,6.3,-s*22.5)
 box(6,7.44*s,y+2.35,0,3.8,.47,6.45,-s*22.5)
 box(1,8.44*s,y-.95,0,3,2.62,6.75)
 box(19,8.58*s,y-1.6,0,3.14,.47,7.02)
 box(3,9.23*s,y+1.7,0,1.63,3.6,4.34,-s*22.5)
 box(5,9.95*s,y+3.26,0,.89,2.65,2.4,-s*22.5)
 box(37,10.36*s,y+4.37,0,.53,.74,1.39,-s*22.5)
 sides(q=>{box(5,6.95*s,y+.35,3.5*q,2,2,.35,45);box(38,6.95*s,y+.35,3.77*q,1.28,1.28,.27,45)})
 })
}
function clasp(y){
 box(2,0,y,0,10.2,1.66,6.34)
 sides(s=>{
 box(5,0,y+.54*s,0,10.4,.36,6.57)
 box(4,5.06*s,y-.6,0,1.36,3.18,5.74,-s*22.5)
 box(19,5.7*s,y-1.34,0,.45,1.11,4.69,-s*22.5)
 for(let [z,w,c] of [[3.46,2.67,1],[3.72,2.29,6],[3.95,1.73,2],[4.18,1.02,36]])box(c,0,y,s*z,w,w,.37,45)
 })
}
function cuff(x,y){
 sides(s=>{
  box(3,x+s*2.82,y+1.6,.57,.67,2.3,4.17,-22.5,'x')
  box(6,x+s*3.1,y+1.54,.6,.35,.37,4.52,-22.5,'x')
  box(37,x+s*3.24,y+.28,0,.45,1.11,1.11,45,'x')
 })
 box(3,x,y+.51,0,6.07,1.63,6.07)
 box(20,x,y+.96,0,6.15,.42,6.15)
 box(5,x,y-.48,0,6.18,.44,6.18)
 sides(s=>{box(1,x,y,3.12*s,2.29,2.29,.43,45);box(38,x,y,3.44*s,1.35,1.35,.3,45)})
}
function helmet(){
 box(2,0,10.68,0,9.94,2.65,9.86)
 box(4,0,12,0,9.33,.68,9.51)
 box(3,0,6.28,4.27,9.62,7.35,1.31)
 sides(s=>{
 box(2,s*4.28,6.94,0,1.61,8.2,9.46)
 box(5,s*4.63,7.09,-4.86,.75,7.6,1)
 box(3,s*3.23,4,-4.69,2.12,3,1.45)
 box(6,s*2.15,9.62,-5.24,4.25,.78,.62,s*22.5)
 box(33,s*2.34,8.26,-4.58,2.45,.6,.44,s*22.5)
 })
 box(0,0,7,-4.17,7.59,6.6,.49)
 box(1,0,4.52,-4.74,5.91,3.22,.93)
 box(3,0,5.72,-5.25,2.08,4.12,1.05)
 box(24,0,5.18,-5.81,.59,2.87,.31)
 box(2,0,12.25,0,4,.65,9.24)
 box(4,0,12.68,0,1.75,.4,9.19)
 box(21,0,12.94,0,.51,.22,8.52)
 box(1,0,7,5.02,6.85,4.84,.34)
 box(17,0,7.77,5.32,1.68,1.68,.37,45)
 sides(s=>{box(5,2.01*s,5.84,5.31,4.55,.47,.44,s*22.5)})
 core(0,10.45,-4.8,.7,1);horns(7)
}
function chest(){
 box(1,0,7.5,0,9.63,12.09,5.85)
 for(let j=0;j<4;j++){
 box(3,0,2.2+j*1.52,0,9.27,.55,6.17)
 sides(s=>box(j===2?19:5,2.63*s,5+j*1.51,-3.16,4.94,.55,.63,s*22.5))
 }
 box(2,0,10,0,10,5.47,6.09)
 sides(s=>box(6,s*2.22,10.59,-3.39,5.51,.85,.87,s*22.5))
 core(0,8.46,-3,1.1,4);shoulder(11)
 sides(s=>{
 for(let i=0;i<3;i++)box(i===1?17:5,2.43*s,6+i*2,3.31,5.3,.57,.5,22.5*s)
 })
 core(0,9.55,3,.82,8)
}
function trousers(){
 box(1,0,11.5,0,9.6,4.1,5.91);clasp(13)
 sides(s=>{
 box(2,s*2.59,5.42,0,4.78,10.45,5.48)
 for(let i=0;i<3;i++)box(i===1?22:4,s*2.59,4.95+i*2,0,4.92,1,5.65)
 box(4,s*2.59,2.2,-2.81,2.74,2.74,.65,45)
 box(34,s*2.59,2.2,-3.2,1.49,1.49,.33,45)
 box(1,s*4.96,4.57,0,.42,7.22,3.39)
 for(let j=0;j<3;j++)box(j===1?39:5,s*5.21,3.18+j*1.48,0,.36,.63,3.42,-22.5,'x')
 box(6,s*2.64,5.7,-2.95,4.76,.48,.54,s*22.5)
 box(3,s*2.64,8.21,-2.86,4.67,1.54,.49,s*22.5)
 })
}
function boots(){
 sides(s=>{
 let x=3.38*s
 box(2,x,7.2,0,5.67,8.69,5.72)
 box(3,x,4.5,-1.23,6,3.79,8.43)
 box(1,x,2.66,-1.23,6.26,.91,8.78)
 box(21,x,3.25,-1.23,6.26,.42,8.78)
 box(4,x,6.25,-3.64,5.76,1.63,3.33,-22.5,'x')
 box(1,x,4.76,-5.43,5.75,1.65,.43)
 box(6,x,5.24,-5.71,5.82,.38,.38)
 box(34,x,4.36,-5.72,1.57,.44,.37)
 box(2,x+s*2.96,5.12,-.22,.42,4,5.78)
 for(let j=0;j<2;j++)box(5+j*15,x+s*3.17,4.37+j*1.18,-.34,.37,.45,5.68,-22.5,'x')
 box(18,x,6.4,2.86,1.08,4.59,.48)
 cuff(x,10.77)
 })
}
function voidKey(){
 // Double-cut bit, inlaid shaft, and a suspended gem inside a diamond bow.
 box(1,0,5.1,0,1.9,12.7,1.9)
 box(4,0,5.1,0,1.37,12.59,2.1)
 for(let i=0;i<11;i++)box(17+i,0,i+.16,0,.47,1.01,2.18)
 for(let [y,w] of [[.28,4.27],[3.3,3.04]]){
  box(2,w/2,y,0,w,1.78,1.53)
  box(6,w/2,y+.46,0,w,.37,1.62)
  box(4,w-.48,y-.32,0,.99,2.32,1.73)
  box(y<1?32:38,w-.48,y-.98,0,1.03,.53,1.78)
 }
 for(let y of [-.78,6.12,8.35,9.46]){
  box(2,0,y,0,2.8,.87,2.38)
  box(6,0,y+.23,0,2.85,.21,2.48)
 }
 const cy=14.32
 sides(s=>{
  sides(d=>{
   let a=-45*s*d
   box(1,s*2.59,cy+d*2.59,0,7.56,1.95,2.48,a)
   box(5,s*2.88,cy+d*2.88,0,6.72,.38,2.6,a)
   box(17+(s+1)*4+(d+1)*2,s*2.49,cy+d*2.49,0,6.63,.66,2.67,a)
  })
  core(s*5.22,cy,0,.57,4)
  box(3,s*4.68,cy+2.55,0,.95,3.5,1.28,-s*22.5)
  box(7,s*5.4,cy+4.22,0,.55,1.34,.82,-s*22.5)
 })
 core(0,cy,0,1.09,2)
 core(0,cy+5.25,0,.76,9)
}
function singularity(){
 // Two counter-rotating bands on a black stepped sphere. Each phase gets
 // its own interpolated texture channel, so no server-side animation loop.
 for(let i=-3;i<=3;i++){
  let w=2*Math.sqrt(15.7-i*i)
  box(0,0,8+i,0,w,1.0,w*.65)
 }
 for(let i=0;i<32;i++){
  let angle=i*Math.PI/16,x=Math.cos(angle),y=Math.sin(angle)
  const depth=i%2*.16
  box(16+(i%16),4.36*x,8+4.36*y,0,1.06,1.06,1.06+depth,45)
  box(32+(15-i%16),3.92*x,8+3.92*y,-1.28,.56,.56,.57+depth,45)
  let u=7.65*x,v=1.75*y
  box(16+(15-i%16),u*.966-v*.259,8+u*.259+v*.966,-4.6*y,1.64,.52+depth,.67,22.5)
  if(i%4===0)box(32+i%16,x*6,8+y*6,.5,.5,.5,.65,45)
  if(i%16<11){let r=5.1+(i%16)*.14;box(16+(i+3)%16,x*r,8+y*r,0,.62,.62,.47,45)}
 }
}
const designs={sword,mace,pickaxe,spear,helmet,chestplate:chest,leggings:trousers,boots,
 void_key:voidKey,singularity,
 relief_crown:()=>horns(8),relief_shoulders:()=>shoulder(8),relief_belt:()=>clasp(8),relief_boot:()=>cuff(0,8)}
function build(name){
 parts=[];designs[name]()
 return parts
}
function model(name){
 const elements=build(name)
 let file={textures:{skin:'fb_void:item/prism',particle:'fb_void:item/prism'},ambientocclusion:false,elements}
 let item={model:{type:'minecraft:model',model:'fb_void:item/solid_'+name}}
 if(!name.startsWith('relief_')){
 const worn=(names.includes(name)&&names.indexOf(name)<4)||name==='singularity',point=name==='spear'
 let [height,size]=({sword:[14.5,.58],mace:[12,.59],spear:[9.5,.4],pickaxe:[9.4,.48],helmet:[10,.83],chestplate:[8.3,.65],leggings:[7.4,.85],boots:[7,.91],void_key:[10,.68],singularity:[8,.86]})[name]
 const form=(rotation,translation,s)=>({rotation,translation,scale:[s,s,s]})
 const tilt=worn?0:name==='pickaxe'?-23:-37
 const rot=tilt*Math.PI/180
 let offset=(height-8)*size
 const handScale=worn?.67:point?.85:name==='pickaxe'?.73:.84
 file.display={
 gui:form([18,worn?150:158,tilt],[r(-offset*Math.sin(rot)),r(-offset*Math.cos(rot)),0],size),
 ground:form([0,0,point?-80:0],[0,2,0],.46*size),
 fixed:form([0,180,0],[0,r((8-height)*size),0],size),
 firstperson_righthand:form([0,worn?145:-59,worn?0:8],[1,1,-1],handScale),
 firstperson_lefthand:form([0,worn?145:59,worn?0:-8],[1,1,-1],handScale),
 thirdperson_righthand:form([0,worn?180:-85,worn?0:1],[0,2,1],worn?.63:point?1:.91),
 thirdperson_lefthand:form([0,worn?180:85,worn?0:-1],[0,2,1],worn?.63:point?1:.91)
 }
 if(point)item.swap_animation_scale=1.95
 }
 data('models/item/solid_'+name,file);data('items/'+name,item)
}
if(require.main===module)for(let name of Object.keys(designs))model(name)
module.exports={build,pigment,designs}
