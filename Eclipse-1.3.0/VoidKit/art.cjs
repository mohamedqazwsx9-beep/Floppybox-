// Original pixel art for FloppyBox. All geometry is defined in logical pixels.
const fs=require('node:fs'),{PNG}=require('pngjs')
const pack='dist/fb_void/',root=pack+'resourcepack/assets/fb_void/'
function write(path,content){fs.mkdirSync(path.slice(0,path.lastIndexOf('/')),{recursive:true});fs.writeFileSync(path,content)}
const json=(p,x)=>write(root+p,JSON.stringify(x)),png=(p,x)=>write(root+'textures/'+p+'.png',PNG.sync.write(x))
const pic=(width,height=width)=>new PNG({width,height})
const colors=['090615','15102e','27174b','402672','6844a6','9d6ff4','d8baff','faf4ff','771aff','b53fff','f3a5ff','40239a','2371ac','24c6e1','9dffff','f5ffff']
const palette=colors.map(s=>s.match(/../g).map(x=>parseInt(x,16)))
function put(im,x,y,c){x=Math.round(x);y=Math.round(y);if(x<0||x>=im.width||y<0||y>=im.height)return
 im.data.set([...(Array.isArray(c)?c:palette[+c]),255],4*(x+y*im.width))}
function blit(to,from,x,y,s=1,sx=0,sy=0,w=from.width,h=from.height,flip=false){
 for(let a=0;a<w;a++)for(let b=0;b<h;b++){
 let i=4*(sx+(flip?w-1-a:a)+(sy+b)*from.width)
 if(from.data[i+3])for(let u=0;u<s;u++)for(let v=0;v<s;v++)put(to,x+a*s+u,y+b*s+v,[...from.data.subarray(i,i+3)])
 }}
function stroke(im,c,x,y,X,Y,r=0){let n=Math.max(Math.abs(x-X),Math.abs(y-Y),1)
 for(let i=0;i<=n;i++)for(let a=-r;a<=r;a++)for(let b=-r;b<=r;b++)if(Math.abs(a)+Math.abs(b)<=r)put(im,x+a+(X-x)*i/n,y+b+(Y-y)*i/n,c)}
const mix=(a,b,t)=>palette[a].map((c,j)=>Math.round(c+(palette[b][j]-c)*t))
const TAU=Math.PI*2
function light(t,hue=0){
 let ramp=hue?[12,13,14,15,14,13,12]:[8,9,10,7,10,9,8],u=6*(t-Math.floor(t)),i=Math.min(5,Math.floor(u))
 return mix(ramp[i],ramp[i+1],u-i)
}
function star(m,x,y,t,hue=0){
 let v=Math.sin(TAU*t)*.5+.5
 if(v>.25)for(let [a,b] of [[1,0],[-1,0],[0,1],[0,-1]])put(m,x+a,y+b,light(.27*v,hue))
 if(v>.78){put(m,x,y-2,hue?12:5);put(m,x,y+2,hue?12:5)}
 if(v>.09)put(m,x,y,v>.48?7:hue?14:6)
}
function outline(im){
 let m=pic(im.width,im.height)
 for(let i=0;i<im.width;i++)for(let j=0;j<im.height;j++)if(im.data[4*(i+j*im.width)+3])stroke(m,0,i,j,i,j,1)
 blit(m,im,0,0);return m
}
function weapon(type,t){
 const m=pic(32),line=(...a)=>stroke(m,...a),p=(...a)=>put(m,...a)
 const grip=(a,b)=>{
 line(1,a,31-a,b,31-b,1);line(4,a,30-a,b,30-b);line(2,a,31-a,b,31-b)
 for(let i=a;i<=b;i+=3){line(5,i-1,31-i,i,32-i);p(i,31-i,3);p(i,32-i,1)}
 line(3,a,31-a,a,31-a,2);line(1,a,31-a,a,31-a,1);p(a,31-a,light(t,1))
 }
 const eye=(x,y,r)=>{
 for(let d=r;d>=0;d--)line([15,13,11,1,5,2,1][d],x,y,x,y,d)
 p(x,y,light(t,1));p(x-1,y,light(t+.17,1));p(x,y-1,14)
 }
 if(type==='sword'){
 grip(3,10)
 // Broad split-edged crystal blade with stepped quillons.
 for(let i=10;i<=29;i++){
 let y=31-i,w=Math.min(4,29-i,Math.floor((i-8)/2)+1)
 for(let v=-w;v<=w;v++)p(i,y+v,v===-w?6:v===w?4:v<-1?5:v>1?2:1)
 if(i>11&&i<29){p(i,y,light(t+i/18));p(i,y+1,3)}
 if(i%5===1&&i>15&&i<=23){p(i-2,y-3,3);p(i-1,y-4,9);p(i+1,y+4,4)}
 }
 for(let s=0;s<2;s++){
 const pts=[[2,15],[3,18],[6,21],[9,21],[11,19],[8,18],[6,18],[4,16]]
 for(let [x,y] of pts){let a=s?31-y:x,b=s?31-x:y;line(2,a,b,a,b,1);p(a,b,5)}
 }
 line(3,3,18,13,28,1);line(1,3,18,13,28);line(5,4,17,14,27)
 p(3,15,10);p(16,28,10);eye(9,22,4);star(m,22,6,t);star(m,15,14,t+.53,1)
 }else if(type==='spear'){
 grip(2,20)
 line(5,6,24,19,11);line(1,6,25,20,11)
 for(let i=8;i<19;i+=3)p(i,31-i,light(t+i/12,1))
 for(let i=17;i<=30;i++){
 let y=31-i,w=Math.min(30-i,i-15,4)
 for(let v=-w;v<=w;v++)p(i,y+v,Math.abs(v)===w?v<0?6:5:Math.abs(v)===w-1?3:1)
 p(i,y,light(t+i/14,1))
 }
 for(let s=0;s<2;s++){
 const L=(c,x,y,X,Y,r)=>s?line(c,31-y,31-x,31-Y,31-X,r):line(c,x,y,X,Y,r)
 L(2,13,13,20,6,1);L(5,13,12,20,5);L(9,14,12,18,8);L(4,15,12,18,13,1);L(3,16,13,12,17)
 }
 eye(18,13,3);star(m,25,5,t+.5);star(m,13,19,t,1)
 }else if(type==='mace'){
 grip(3,17)
 for(let i=0;i<4;i++){
 let dx=[-1,1,1,-1][i],dy=[-1,-1,1,1][i]
 let x=20+dx*6,y=11+dy*6
 line(2,x,y,x+2*dx,y+2*dy,2);line(4,x,y,x+3*dx,y+3*dy)
 line(3,x,y,x-dx*5,y+dy*2,1);line(6,x,y-dy,x-dx*5,y+dy)
 }
 for(let x=-10;x<=10;x++)for(let y=-10;y<=10;y++){
 let d=Math.abs(x)+Math.abs(y),a=Math.max(Math.abs(x),Math.abs(y))
 if(d<=13&&a<=9)p(20+x,11+y,a===9||d===13?y<0?5:3:d>=11?2:1)
 }
 for(let i=0;i<4;i++)for(let j=-4;j<=4;j++){
 let a=8-Math.abs(j),x=[j,a,-j,-a][i],y=[-a,j,a,-j][i]
 p(20+x,11+y,light(t+i*.25+j/34))
 }
 for(let r=6;r>=0;r--)line([15,14,13,11,2,5,3][r],20,11,20,11,r)
 eye(20,11,4);star(m,20,11,t,1);star(m,14,3,t+.4)
 }else{
 grip(3,23)
 for(let i=0;i<21;i++){
 const ax=8+i,ay=3+Math.round(.04*i*i),w=Math.min(i,4,21-i)
 for(let j=0;j<=w;j++)p(ax,ay+j,j===0?6:j===1?4:j===w?3:1)
 if(w>=3)p(ax,ay+2,light(t+i/22))
 }
 for(let i=0;i<19;i++){
 let a=21+Math.round(7*Math.sin(i/18*Math.PI/2)),b=4+i
 for(let j=0;j<Math.min(5,19-i);j++)p(a-j,b,j===0?6:j===1?4:j===3?3:1)
 if(i<16)p(a-2,b,light(t+(18+i)/30))
 }
 line(3,14,6,24,16,1);line(5,15,5,25,15)
 line(4,17,10,19,12,1);eye(21,9,4);star(m,11,3,t);star(m,28,19,t+.4,1)
 }
 return outline(m)
}
function armor(t,legs){
 let m=pic(128,64)
 function panel(x,y,w,h,kind){
 for(let a=0;a<w;a++)for(let b=0;b<h;b++){
 let d=Math.min(a,w-1-a),r=Math.abs(a-(w-1)/2),u=b-Math.floor(d/2)
 let color=b===0?5:b===1?4:d===0?1:b===h-1?0:d===1?3:(a+b)%7===0?2:1
 let neon=light(t+(a+b)/27),spark=light(t-b/29,1)
 if(kind==='helm'){
 if(b===3+Math.floor(d/3))color=4
 if(b===4+Math.floor(d/3))color=neon
 if(b>6&&b<12&&d>=2)color=0
 if(d<3&&b>=6&&b<=14)color=d===1?5:1
 if((b===7+Math.floor(d/3)||b===8+Math.floor(d/3))&&d>=2&&d<7)color=b===7+Math.floor(d/3)?spark:12
 if(b>=11&&d>=3)color=(b===14-Math.floor(d/4)?4:2)
 if(r<1&&b>=10)color=3
 } else if(kind==='chest'||kind==='back'){
 if(b>14&&u%4===0)color=3
 if(b===7+Math.floor(d*.67)||b===13+Math.floor(d*.67))color=4
 if(b===8+Math.floor(d*.67))color=neon
 if(b===3+Math.floor(d/2))color=5
 if(b>20)color=b===22?4:1
 }else if(kind==='arm'){
 if(b===3||b===17)color=6
 if(b===5||b===19)color=neon
 if(b>6&&b<14)color=b%4===0?3:1
 if(b===15)color=3
 if(b===21&&d>=2)color=spark
 }else if(kind==='boot'){
 if(b<11)continue
 color=b===11?5:b===13?neon:b===21?4:b>=22?0:color
 if(b===15+Math.floor(d/2))color=3
 if(d===3&&b===18)color=spark
 }else if(kind==='pants'){
 if(b>=16)continue
 if(b===4||b===10+Math.floor(d/2))color=4
 if(b===7+Math.floor(d/2))color=neon
 if(b===12&&d===3)color=spark
 }else if(kind==='belt'){
 if(b<16)continue
 color=b===16?4:b===22?5:b===19?neon:1
 }else if(kind==='helmSide'){
 if(b===5||b===13)color=4
 if(b===7+Math.floor(d/3))color=neon
 if(d===3&&b===9)color=spark
 }else if(kind==='top'&&(d===2||b===2||b===h-3))color=3
 put(m,x+a,y+b,color)
 }}
 function gem(cx,cy,r){
 for(let j=r;j>=0;j--)stroke(m,[15,light(t,1),12,2,light(t),3,1][j],cx,cy,cx,cy,j)
 }
 function piece(x,y,w,h,z,kind,side=kind,back=side){
 panel(x+z,y,w,z,'top');panel(x+z+w,y,w,z,'top')
 panel(x,y+z,z,h,side);panel(x+z,y+z,w,h,kind)
 panel(x+z+w,y+z,z,h,side);panel(x+z+w+z,y+z,w,h,back)
 }
 if(!legs){
 piece(0,0,16,16,16,'helm','helmSide')
 piece(32,32,16,24,8,'chest','back','back')
 piece(80,32,8,24,8,'arm')
 piece(0,32,8,24,8,'boot')
 gem(23,20,3);gem(47,50,5);gem(71,50,4)
 for(let [x,y] of [[43,45],[54,46],[67,58],[11,59],[36,19],[91,44]])put(m,x,y,light(t+y*.14,1))
 }else{
 piece(32,32,16,24,8,'belt')
 piece(0,32,8,24,8,'pants')
 gem(47,59,3)
 }
 return m
}
function armorItem(type,t){
 const a=armor(t,false),b=armor(t,true),m=pic(32)
 const move=(src,x,y,w,h,X,Y,flip=false)=>blit(m,src,X,Y,1,x,y,w,h,flip)
 if(type==='helmet'){
 move(a,16,16,16,16,8,8)
 for(let x=0;x<6;x++){
 let X=x<3?5+x:21+x-3
 if(x>2)X+=3
 stroke(m,3,X,11,X+(x<3?-2:2),6+x%3,1)
 }
 for(let s of [-1,1]){stroke(m,5,16+s*8,13,16+s*11,5);put(m,16+s*11,4,light(t))}
 }else if(type==='chestplate'){
 move(a,40,40,16,23,8,5);move(a,88,40,8,12,2,5);move(a,88,40,8,12,22,5,true)
 for(let x=12;x<20;x++)for(let y=5;y<8;y++)put(m,x,y,1)
 }else if(type==='leggings'){
 for(let side of [0,1]){move(b,8,40,8,16,6+12*side,10,side);move(b,8,49,8,7,6+12*side,22,side)}
 move(b,40,56,16,8,8,4)
 }else{for(let side of [0,1]){
 let x=6+11*side;move(a,8,51,8,13,x,9,side)
 move(a,8,58,8,6,x+(side?4:-4),18,side)
 }}
 star(m,22,9,t);return outline(m)
}
const names=['helmet','chestplate','leggings','boots','sword','mace','pickaxe','spear']
function make(){
 write(pack+'pack.yml','author: FloppyBox\nversion: "1.0"\ndescription: FloppyBox Void collection\nnamespace: fb_void\n')
 for(let [i,name] of names.entries()){
 let sprite=pic(32,32*32)
 for(let j=0;j<32;j++)blit(sprite,i<4?armorItem(name,j/32):weapon(name,j/32),0,j*32)
 png('item/'+name,sprite)
 json('textures/item/'+name+'.png.mcmeta',{animation:{frametime:2,interpolate:true}})
 const model=n=>({type:'minecraft:model',model:'fb_void:item/'+n})
 let item={model:model(name)}
 const handheld=(key,parent)=>json('models/item/'+key+'.json',{parent:'minecraft:item/'+parent,textures:{layer0:'fb_void:item/'+name}})
 handheld(name,i<4||name==='spear'?'generated':'handheld')
 if(name==='spear'){
 handheld('spear_in_hand','spear_in_hand')
 item={swap_animation_scale:1.95,model:{type:'minecraft:select',property:'minecraft:display_context',cases:[{when:['gui','ground','fixed','on_shelf'],model:model(name)}],fallback:model('spear_in_hand')}}
 }
 json('items/'+name+'.json',item)
 }
 for(let j=0;j<16;j++){
 const id='pulse_'+j,layers={}
 for(let layer of ['humanoid','humanoid_leggings']){
 layers[layer]=[{texture:'fb_void:'+id}]
 png('entity/equipment/'+layer+'/'+id,armor(j/16,layer.endsWith('leggings')))
 }
 json('equipment/'+id+'.json',{layers})
 }
}
if(require.main===module)make()
module.exports={names,armor,armorItem,weapon,put,pic,blit,write}
