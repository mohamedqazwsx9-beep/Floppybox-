const {names,armor,armorItem,weapon,put,pic,blit,write}=require('./art.cjs')
const {PNG}=require('pngjs')
for(let j=0;j<32;j++){
 let t=j/32,m=pic(224,112)
 for(let y=0;y<112;y++)for(let x=0;x<224;x++){
 let v=Math.max(0,1-Math.hypot((x-42)*.89,y-47)/69)
 put(m,x,y,[11+29*v,7+14*v,28+54*v])
 if((x*1297+y*7811+12*x*y)%167===0)put(m,x,y,[58+34*v,43+32*v,105+48*v])
 }
 let a=armor(t,false),b=armor(t,true)
 for(let i=0;i<2;i++){
 let x=32+9*i
 blit(m,b,x,67,1,8,40,8,24,i);blit(m,a,x,67,1,8,40,8,24,i)
 blit(m,a,22+i*29,44,1,88,40,8,24,i)
 }
 blit(m,a,32,44,1,40,40,16,24);blit(m,b,32,44,1,40,40,16,24)
 blit(m,a,32,27,1,16,16,16,16)
 for(let i=0;i<8;i++){
 let x=61+i%4*40,y=i<4?18:62
 for(let b=0;b<36;b++)for(let d=0;d<36;d++)put(m,x+b,y+d,d===35?[72,43,122]:[28,20,54])
 blit(m,i<4?armorItem(names[i],t):weapon(names[i],t),x+2,y+2)
 }
 let large=pic(896,448);blit(large,m,0,0,4)
 write('build/frames/'+String(j).padStart(2,'0')+'.png',PNG.sync.write(large))
}
