// Eclipse Armory. Original solid meshes and animated 4x4-tile metal, enamel and light atlas.
const fs=require('node:fs'),path=require('node:path'),{PNG}=require('pngjs'),assert=require('node:assert/strict')
const pack='dist/fb_gems/',root=pack+'resourcepack/assets/fb_gems/'
function save(file,content){fs.mkdirSync(path.dirname(file),{recursive:true});fs.writeFileSync(file,content)}
const json=(p,v)=>save(root+p,JSON.stringify(v))
save(pack+'pack.yml','author: FloppyBox\nversion: "1.3.0"\ndescription: Eclipse Armory\nnamespace: fb_gems\n')
const rows=[...fs.readFileSync('src/Relic.java','utf8').matchAll(/^    ([A-Z_]+)\("([^"]+)",0x([A-F0-9]+),"([^"]+)","([^"]+)","([^"]+)"\)/gm)]
assert.equal(rows.length,24)
const trim=['BFC4FF','FFD34A','FFFFFF','4AF1CF','FFD17D','E1E3FC','FFF2B0','E2FF64','90FAFF','D5FFE7','EEFFFF','9BCEFF','ECE0BC','F6B2FF','6AE6FA','E1F7FF','FFCC73','F0E7AA','FBFCFF','FFDD6B','995BFA','FFF2A5','F1C675','91F7FF']
const rgb=hex=>hex.match(/../g).map(x=>parseInt(x,16))
const mix=(a,b,f)=>a.map((v,i)=>Math.round(v+(b[i]-v)*f))
// Four material families per atlas. Each animation occupies 16 frames.
function atlas(n,id,main,accent){
 const png=new PNG({width:64,height:1024})
 const dark=rgb('09091A'),white=rgb('FFFFFF')
 const pal=[dark,mix(dark,main,.19),mix(dark,main,.42),mix(dark,accent,.54),accent,mix(accent,white,.66),main,white]
 const motif=[0x1329,0x3254,0x6949,0x0D91,0x9996,0x9629,0x6f96,0x6546,0x8221,0x2312,0x3363,0x6469,0x4849,0x6a96,0x369c,0x6246,0x9606,0x99f6,0x6429,0x4216,0x6d96,0x6796,0x8e71,0x49f2][n]
 for(let frame=0;frame<16;frame++) for(let tile=0;tile<16;tile++) for(let j=0;j<16;j++)for(let i=0;i<16;i++){
   let c=pal[tile],u=Math.min(i,15-i),v=Math.min(j,15-j),edge=Math.min(u,v)
   const phase=2*Math.PI*(frame+(tile-8)*2-j*.39)/16, sweep=(i+2*j+n-frame*3+96)%48
   const nick=(i*17+j*11+n*7+i*j*3)%23
   let f=(i===0||j===0)?.17:(i===15||j===15)?-.24:nick===0?.08:nick===2?-.08:(i-j)*.004
   if(tile===1||tile===2){
     const foil=((motif>>(Math.floor(u/2)+4*Math.floor(v/2)))&1)!==0
     if(edge===1)c=mix(c,accent,.24)
     if(foil&&edge>=2)c=mix(c,main,.18)
     if((u===2||u===5)&&v>1&&foil)c=mix(c,accent,.38)
     if((i+j)%12<3)f+=.065
   }
   if(tile===3||tile===4||tile===5){
      f+=i<j?.06:-.14
      if(sweep<4)f+=.29
      if((i+j)%15<=2)f+=.08
   }
   if(tile>=8){
     c=mix(mix(dark,main,.72),mix(main,white,.55),.5+.5*Math.cos(phase))
     if(u<=1)c=mix(dark,main,.59)
     else if(u>=6)c=mix(c,white,.44)
     if((v+u===8||v+u===9)&&u>=3)c=mix(c,white,.33)
     if(sweep<2&&edge>=1)c=mix(c,white,.47)
   }
   const color=mix(c,f>0?white:dark,Math.abs(f))
   let offset=((frame*64+Math.floor(tile/4)*16+j)*64+tile%4*16+i)*4
   png.data.set([...color,255],offset)
 }
 save(root+'textures/item/'+id+'.png',PNG.sync.write(png,{deflateLevel:9,deflateStrategy:0,filterType:0}))
 json('textures/item/'+id+'.png.mcmeta',{animation:{frametime:2,interpolate:true}})
}
const designs=[],r=x=>Math.round(x*1000)/1000
for(let [n,[,key,name,tint,power,description,sound]] of rows.entries()){
 const id=key.toLowerCase(),spear=(n>17&&n<21)||n===23,mace=(n>=15&&n<18)||n===22,parts=[]
 atlas(n,id,rgb(tint),rgb(trim[n]))
 function box(c,x,y,w,h,d=1.2,angle=0,z=0,axis='z'){
   let center=[8+x,y,8+z].map(r),size=[w,h,d]
   const b={from:center.map((v,i)=>r(v-size[i]/2)),to:center.map((v,i)=>r(v+size[i]/2)),faces:{}}
   let u=c%4*4,v=Math.floor(c/4)*4
   for(let f of ['north','south','up','down','east','west'])b.faces[f]={uv:[u+.1,v+.1,u+3.9,v+3.9],texture:'#skin'}
   if(angle)b.rotation={origin:center,angle,axis}
   if(c>=8||c===7){b.shade=false;b.light_emission=12}
   for(let i=0;i<3;i++)assert(b.from[i]>=-16&&b.to[i]<=32&&b.from[i]<b.to[i])
   parts.push(b)
 }
 const mirror=cb=>{for(let s of [-1,1])cb(s)}
 function crystal(x,y,width,d=2.2,phase=0){
   box(0,x,y,width,width,d,45)
   box(4,x,y,width*.8,width*.8,d+.15,45)
   box(8+phase%8,x,y,width*.61,width*.61,d+.37,45)
   box(7,x,y,width*.27,width*.27,d+.55,45)
 }
 function thorn(x,y,s,len=3,c=4){
   box(1,x,y,1.27,len,1.44,s*22.5)
   box(c,x,y,.68,len-.25,1.54,s*22.5)
   box(10,x-.2*s*len,y+.48*len,.6,.87,1.1,s*22.5)
 }
 function blade(widths,heights,offsets=[],start=10.4){
   let y=start
   widths.forEach((width,i)=>{
      let h=heights[i],x=offsets[i]||0
      box(1,x,y+h/2,width,h,1.16)
      box(2,x,y+h/2,width*.7,h,1.28)
      box(8+(i+n)%8,x,y+h/2,Math.min(.54,width*.6),h,1.49)
      mirror(s=>box(s===-1?4:3,x+s*width*.47,y+h/2,.27,h,1.21))
      y+=h
   })
 }
 // Grip, bindings, pommel and scabbard throat. Main grip is at y=7.
 let base=spear?-5.8:mace?.1:3.3,shoulder=spear?17:mace?13:10.4
 box(0,0,(base+shoulder)/2,1.35,shoulder-base,1.35)
 for(let y=base+.55,j=0;y<shoulder-.3;y+=spear?1.95:1.04,j++)
   box(j%4===0?4:j%2?2:1,0,y,1.55,j%4===0?.36:.68,1.55)
 crystal(0,base,1.58,1.7,n)
 box(4,0,shoulder-.69,2.1,.5,2)
 if(!spear&&!mace){
    let span=[6.5,6,6,5.4,6.4,7,6,5.5,7,6.8,5.2,7.5,7.4,6.8,6][n]??6.8
    box(0,0,10,span,1.1,1.9)
    box(3,0,10,span-.4,.6,2.05)
    mirror(s=>{
       let rot=[-45,22.5,45,-22.5,0][n%5]*s
       box(1,s*span*.42,10.4,2.8,1.23,1.83,rot)
       box(4,s*span*.42,10.4,2.55,.55,2.08,rot)
       if(n%3!==1)box(8+n%8,s*(span*.42+1),10.45+Math.sin(rot*Math.PI/180),.85,.85,1.6,45)
    })
 }
 switch(id){
 case 'shadowfang':
    blade([3.2,2.6,2,1.5,.9],[3,4,3,2,2],[0,.3,.6,1,1.36])
    for(let i=0;i<3;i++)thorn(-1.72+i*.39,13.4+i*2.85,1,2.8,10+i)
    break
 case 'inferno_blade':
    blade([3,3.8,3,2.5,1.5,.88],[3,2,2.3,2,2.6,1.5],[0,.4,0,-.55,0,.7])
    thorn(2,14,-1,4,9);thorn(-1.9,17,1,3.5,11);thorn(1.35,20,-1,2.7,13);break
 case 'frostbite':
    blade([2.5,3.6,2.3,1.5,.72],[2,4.7,3.5,2.35,2.2])
    mirror(s=>{thorn(s*2.12,13,-s,4.7,10);crystal(s*2.85,16,.91,1.38,4)})
    break
 case 'voidfang':
    mirror(s=>{box(1,s*1.35,15.4,1.4,10,1.45);box(9,s*1.06,15.4,.48,10,1.62);thorn(s*1,21.5,s,3.55,4)})
    crystal(0,17,1.86,1.85,4);box(14,0,13.5,.4,2.4,.4);break
 case 'bloodmoon':
    blade([1.8,2,1.6,1],[4,4,2.6,2.8],[0,-.1,-.5,-.88])
    for(let i=0;i<7;i++){
       let a=(i-3)*Math.PI/8
       box(1,Math.cos(a)*3-.3,18.5+Math.sin(a)*4.1,1.64,1.8,1.25)
       box(8+i,Math.cos(a)*3.25-.3,18.5+Math.sin(a)*4.1,.76,1.85,1.32)
    }break
 case 'blackout':
    blade([3.2,3.75,3.15,1.9],[2.5,5,3.25,1.5])
    for(let i=0;i<4;i++)box(0,0,13.25+2.35*i,3,.53,1.68,-22.5)
    crystal(0,16.9,1.93,2.1,6);break
 case 'solar_edge':
    blade([2.4,2.9,1.8,.85],[4,3.5,4,2.3])
    for(let i=0;i<8;i++){
      let a=i*Math.PI/4;box(i%2?4:9,Math.sin(a)*2.65,14.4+Math.cos(a)*2.65,.84,1.33,1.85,i%2?45:0)
    }crystal(0,14.4,2.68,2.05,3);break
 case 'venom':
    blade([2,2.45,2,2.4,2,1.5,.92],[2,2,2,2,2,1.8,1.9],[0,.6,1,.4,-.3,-.87,-.37])
    mirror(s=>thorn(s*2.32,11.26,-s,3.3,6));break
 case 'riftblade':
    blade([2.8,2.3],[2.7,2.1])
    blade([2.4,2,1.3,.73],[2.2,2,2,1.67],[.6,.4,.12,0],16.8)
    crystal(.15,16,.92,1.5,6);mirror(s=>box(10,s*1.65,16.1,.38,3.4,.86,-22.5));break
 case 'windslasher':
    blade([1.9,2.1,1.8,1.42,.84],[3,3,3,2.5,1.75],[0,0,.42,1.06,2.05])
    for(let i=0;i<3;i++)box(i===0?4:9,-2.36-i*.66,11.65+i*.83,3.48-i*.4,.65,1.45,-22.5);break
 case 'phantom_edge':
    blade([1.95,1.5,.7],[5.3,5.35,3.8])
    mirror(s=>{box(2,s*1.95,16,.74,6.25,1.1);thorn(s*1.72,20.2,s,3.35,13)})
    break
 case 'celestial':
    blade([2.8,2,1.6,.87],[3.3,4,4,2.8])
    mirror(s=>{for(let i=0;i<3;i++)box(i===1?4:5,s*(2.08+i*1.17),12.8-.64*i,1,3.4-.5*i,1.7,-45*s)})
    crystal(0,19.5,1.41,1.6,2);break
 case 'executioner':
    blade([3.6,4.5,5.55,4.85],[3,5.5,2,1.12],[0,-.42,-.9,-1.23])
    box(4,-2.3,17.42,.8,6.28,1.74);box(6,-2.96,21.48,.93,2.31,1.62)
    for(let i=0;i<3;i++)box(0,.27,14.5+2*i,1.55,.69,1.62,45);break
 case 'hexblade':
    blade([2.15,1.36,2,1.18,.66],[3,2.5,2,2.7,3.3])
    mirror(s=>{crystal(s*2.33,15.95,1.2,1.5,4);box(11,s*1.56,18,.5,2.55,1.1,22.5*s)})
    crystal(0,17.2,2,2,2);break
 case 'abyss':
    blade([4.3,3.9,3.04,2,1.09],[2,3,3,3,2.9])
    for(let i=0;i<4;i++)mirror(s=>box(8+2*i,s*(.92-i*.14),12.52+i*2.55,2-i*.23,.57,1.64,45*s));break

 case 'thunderbreak':
    box(1,0,16.9,8,6,5.6);box(3,0,17,7.5,4.7,5.84)
    mirror(s=>{
       box(0,s*4.44,17,1.96,7.5,6.42);box(4,s*4.47,17,1.33,6.78,6.67)
       box(10,s*4.5,17,.75,5.38,6.77);box(2,s*5.87,17,1.1,5.44,5.5)
       box(8,s*2.35,17,1.1,6.39,6.09)
    })
    crystal(0,17,4.17,6.46,6);box(5,.19,17,.6,3.98,7.19,-22.5);break
 case 'gravity_crusher':
    box(1,0,16.44,5.8,5.8,5.8,45);box(2,0,16.44,5,5,6,45)
    for(let i=0;i<8;i++){
      let a=i*Math.PI/4
      box(0,4.65*Math.cos(a),16.44+4.65*Math.sin(a),2.65,2.65,3.7,i%2?45:0)
      box(i+8,4.65*Math.cos(a),16.44+4.65*Math.sin(a),1.81,1.81,4,i%2?45:0)
    }
    crystal(0,16.44,3.64,6.3,1);break
 case 'soulbreaker':
    box(0,0,16,6.2,6.65,5.4)
    for(let i=-1;i<=1;i++){box(4,i*1.5,12.85,1.02,2.3,5.69);box(3,i*1.5,13.16,.65,1.76,5.88)}
    mirror(s=>{
       box(2,s*3.1,16,2.18,7.7,4.73,22.5*s)
       box(1,s*4.24,17,1.22,7,3.2,-22.5*s)
       box(10,s*1.38,16.7,1.78,1.16,5.7,22.5*s)
       thorn(s*2.44,20.44,-s,4.36,9)
    });crystal(0,18.55,1.57,5.7,2);break
 case 'phantom_spear':
    blade([2.36,1.66,1.1,.56],[3.25,4,3.29,2.71],[],17)
    mirror(s=>{box(1,2.42*s,20.5,1.05,6.1,1.3);thorn(s*2.02,24.3,s,3.34,10);box(4,s*1.33,18.2,3.46,.92,1.8,s*45)})
    break
 case 'stormpiercer':
    blade([1.98,2.58,1.87,1.37,.64],[3.05,2.6,2.6,2.55,2.64],[0,-.52,.23,.54,.5],17)
    for(let i=0;i<3;i++){box(4,0,18.74+i*2.46,5.9-i,.82,1.91,22.5);box(9+i,0,19.36+i*2.46,5.27-i,.43,1.89,22.5)}
    break
 case 'eclipse_spear':
    blade([2.8,2,1.2,.72],[2,2.5,2.2,1.6],[],22.95)
    for(let i=0;i<12;i++){
      let a=i*Math.PI/6;box(i%2?1:2,Math.cos(a)*3,20.16+3*Math.sin(a),1.64,1.58,1.92)
      box(i%2?4:8+i%8,Math.cos(a)*3,20.16+3*Math.sin(a),1.24,1.24,2.08,45)
    }
    crystal(0,20.16,2.17,2,6);break
 case 'dawnfoil':
    blade([2.31,1.94,1.34,.92,.54],[2.5,3.8,4,2.4,2.1])
    // Swept basket guard with two arcs of sunlit enamel.
    for(let i=0;i<9;i++){
      const a=i*Math.PI/8,x=3.55*Math.sin(a),y=7.1+3.26*Math.cos(a)
      box(1,x,y,1.41,1.34,1.27,45);box(i%2?4:9,x,y,1.16,.47,1.52,45)
    }
    mirror(s=>{fin(1.7*s,12.1,s,3.9,.65,-45);jewel(s*2.83,13.4,.93);thorn(s*1.21,17.1,s,3.1)})
    jewel(0,14.7,1.7);break
 case 'flywheel':
    // Heavy copper ballast and a six-spoke luminous turbine.
    box(0,0,17.1,3.26,9.3,3.85);box(2,0,17.8,6,6,5,45)
    for(let i=0;i<12;i++){
      let a=i*Math.PI/6,x=Math.cos(a),y=Math.sin(a)
      box(i%2?2:1,4.27*x,17.8+4.27*y,2.26,2.26,4.87,i%3?45:0)
      box(i%2?11:4,4.28*x,17.8+4.28*y,1.69,1.69,5.08,45)
      if(i%2===0){box(3,2.81*x,17.8+2.81*y,1.59,1.59,5.29,45);jewel(4.65*x,17.8+4.65*y,1.04,5.34)}
    }
    box(4,0,17.8,3.55,3.55,5.36);crystal(0,17.8,3.86,5.54,4);break
 case 'nightwatch':
    blade([1.66,1.18,.69],[3.75,4.56,3.32],[],18.5)
    mirror(s=>{
      fin(1.86*s,19.5,s,5,.82,45);fin(1.86*s,22.94,s,5,.82,-45)
      box(11,s*3.47,21.2,.51,2.36,1.91)
      thorn(2.84*s,25,s,4.3,9);jewel(3.43*s,21.24,1.21,2.14)
      fin(1.32*s,15.46,s,2.96,.52,-45,3)
    })
    crystal(0,21.2,2.96,2.21,2);box(0,0,21.2,.57,2.86,2.99);break
 default:throw Error(id)
 }
// Distinct relief on both sides, independent of the grip. The shallow
// protrusions and channels are part of the weapon, not additional entities.
 function jewel(x,y,w,d=1.96,c=13){
   box(0,x,y,w,w,d,45);box(c,x,y,w*.69,w*.69,d+.14,45);box(7,x,y,w*.22,w*.22,d+.23,45)
 }
 function fin(x,y,s,w=2,h=1.1,t=45,c=4){
   box(0,x,y,w+.23,h+.18,1.93,t*s)
   box(c,x,y,w,h,2,t*s)
   box(8+n%8,x,y,w*.78,h*.34,2.1,t*s)
 }
 function etch(x,y,s,angle=45,c=4,d=1.72){
   box(c,x,y,.81,.19,d,angle*s)
 }
 // Inset chevron wraps, polished ring and pommel thorns.
 for(let k=0;k<(spear?6:mace?5:3);k++)
   box(k%3===0?3:2,0,(spear?-3:mace?2:4.7)+k*(spear?3.45:mace?2.16:1.55),1.53,.32,1.61,22.5*(k%2?1:-1))
 box(8+(n+4)%8,0,shoulder-1.11,1.74,.19,1.79)
 mirror(s=>box(3,s*.93,base+.14,.3,1.28,1.29,-s*22.5))
 if(spear||mace){
   for(let yy of (spear?[-3.45,3.8,12.4,14.4]:[2,9.3,11.3])){
     box(0,0,yy,1.91,.79,1.91);box(4,0,yy,1.98,.33,1.98)
   }
   for(let yy of (spear?[1,11]:[4.2,8]))jewel(0,yy,.84,1.71,10)
 }
 switch(id){
 case 'shadowfang':
    mirror(s=>{fin(3.21*s,10.94,s,3.1,.94,45,2);fin(3.74*s,9.84,s,2.31,.68,22.5,3)
      box(12,s*4.32,12.19,.42,1.48,.89,s*22.5)
      etch(s*.46,12.7,s);etch(s*.46,13.43,s,45,13)})
    for(let i=0;i<3;i++)jewel(1.62-i*.19,17+i*1.65,.43,1.64,8+i*2)
    break
 case 'inferno_blade':
    mirror(s=>{fin(s*2.85,10.75,s,3.48,1.2,22.5,6);thorn(3.83*s,12.1,-s,3.12,12)
      fin(s*1.63,12.3,s,2.32,.67,45);etch(.43+s*.62,14.57,s,45,5)})
    for(let i=0;i<3;i++)box(9+i*2,1.75-i*.81,18.55+i*1.4,.51,.73,1.41,22.5)
    jewel(-.11,16.3,1,1.71,6);break
 case 'frostbite':
    mirror(s=>{thorn(s*3.48,10,s,3.84,5);fin(2.58*s,10.6,s,2,.8,45,5)
      jewel(4.44*s,8.05,.72,1.3,10)
      for(let j=0;j<3;j++)etch(s*.63,15.2+j*1.04,s,45,j===1?11:5)})
    jewel(0,18.3,1.25,1.64,11);break
 case 'voidfang':
    mirror(s=>{fin(2.45*s,9.32,s,2.73,1.05,-45,2);thorn(3.29*s,8.14,-s,2.6,13)
      fin(2.22*s,12.33,s,2.39,.68,45,4)
      for(let j=0;j<3;j++)etch(1.31*s,14.8+j*1.78,s,22.5,4,1.76)
      jewel(1.35*s,19.28,.73,1.81,10)})
    box(11,0,17,.21,2.86,2.73);break
 case 'bloodmoon':
    // A hook guard, a cabochon and suspended scarlet droplets.
    fin(-3.28,9.26,-1,3.1,1.08,45,3);fin(-4.18,7.27,1,2.4,.63,0,4)
    box(4,-3.23,5.69,2.67,.51,1.21,-45)
    jewel(-2.09,4.76,.91);fin(3.35,10.63,1,3.12,.91,22.5,6)
    for(let i=0;i<3;i++)jewel(-1.88-.28*i,16.3+2.17*i,.88-i*.12,1.32,9+2*i)
    mirror(s=>etch(.4*s,12.96,s,45));jewel(.17,14.2,1,1.78,10);break
 case 'blackout':
    mirror(s=>{box(0,3.68*s,10,.88,3.9,1.55);box(10,3.68*s,10,.39,3.42,1.67)
      box(4,3.68*s,10,1.14,1.1,2.01,45);jewel(3.68*s,10,.93,2.04)
      for(let j=0;j<3;j++)box(12+j,1.86*s,14.4+1.94*j,.51,.48,1.78,45)})
    box(0,0,16.9,.52,1.34,2.82);box(13,0,16.9,.21,.94,2.97);break
 case 'solar_edge':
    for(let i=0;i<8;i++){
      let a=i*Math.PI/4;box(i%2?4:5,Math.sin(a)*3.57,14.4+Math.cos(a)*3.57,.48,i%2?.48:1.06,1.58,i%2?45:0)
    }
    mirror(s=>{fin(s*3.19,9.49,s,2.3,.77,-22.5,4);jewel(s*4.31,9,.79,1.8,9)
      etch(s*.35,19.55,s,45);etch(s*.35,20.52,s,45,5)})
    break
 case 'venom':
    mirror(s=>{fin(2.48*s,9.66,s,2.36,.98,-22.5,6)
      box(4,s*3.54,8.29,.68,2.37,1.12,-s*22.5)
      box(14,s*3.03,7.15,.42,1.09,.82,-s*22.5)
      box(0,s*.71,11.43,1.21,.43,3.2,-s*22.5);box(13,s*.71,11.43,.88,.25,3.29,-s*22.5)})
    for(let [x,y] of [[-.61,14.7],[.14,16.3],[1.59,17.29],[.48,19.1],[-1.42,20.95]])jewel(x,y,.5,1.51,13);break
 case 'riftblade':
    mirror(s=>{fin(3.06*s,10.56,s,2.6,.7,-45,3);jewel(4.41*s,9.21,.95,1.55,9)
      for(let i=0;i<3;i++)box(i%2?4:13,s*(1.72+.57*i),14.9+i*.83,.52,.52,.82,45)
      etch(.5*s,13.43,s,-45,4)})
    jewel(.48,19.2,.96,1.74,10);box(7,0,16.15,3,.18,2.03,-22.5);break
 case 'windslasher':
    fin(2.64,10.05,1,3.17,.82,22.5);fin(3.48,10.97,1,2.5,.57,45,5)
    for(let j=0;j<3;j++){fin(-2.8-j*.87,10.7+j*1.03,1,3.5-j*.35,.56,-22.5,j%2?3:4)
       etch(.05,14.55+j*1.03,1,-22.5,5)}
    box(4,1.92,20.5,1.09,.31,1.61,45);jewel(-3.14,9.12,.92,1.55,12);break
 case 'phantom_edge':
    mirror(s=>{fin(2.35*s,10.9,s,2.28,.74,45,5);fin(3.08*s,11.44,s,2.11,.7,45,2)
      box(5,s*2.35,16.22,.19,5.81,.93)
      jewel(s*1.98,15.97,.91,1.55,10)
      box(14,s*1.98,18.21,.28,1.32,1.25)
      box(12,s*2.66,8.51,.59,1.21,1.37,22.5*s)})
    jewel(0,18.75,1,1.62);break
 case 'celestial':
    mirror(s=>{for(let k=0;k<3;k++){
      box(3,s*(2.08+k*1.17),12.8-.64*k,.31,3.13-.5*k,1.92,-45*s)
      box(8+k*2,s*(2.57+k*1.12),12.22-.61*k,.41,.42,2.17,45)}
      fin(s*2.8,9.42,s,2.18,.68,-22.5,4)
      jewel(s*3.98,8.9,.78,1.67,14)
      etch(s*.55,15.93,s,45,5)})
    box(7,0,19.5,3.44,.27,2.35);box(5,0,19.5,.24,3.64,2.3);break
 case 'executioner':
    mirror(s=>{box(0,3.58*s,10.16,1.68,2.47,2.16,22.5*s);box(4,3.58*s,10.16,1.28,2.14,2.27,22.5*s)
        jewel(s*3.58,10.16,.93,2.4,9)})
    for(let j=0;j<4;j++){box(5,-2.62,14.5+1.82*j,1.66,.47,1.93,-45);box(12,.27,14.5+2*j,.58,.61,1.88,45)}
    box(4,-1.7,22.22,4.11,.48,1.84);box(0,-.8,19.6,1.19,4.31,1.62)
    box(9,-.8,19.6,.33,3.88,1.72);break
 case 'hexblade':
    mirror(s=>{fin(s*2.87,10.8,s,2.56,.82,45,3);thorn(3.56*s,12.37,s,2.7,12)
      box(4,s*2.83,14.43,.21,2.76,.72,22.5*s)
      for(let k=0;k<2;k++)etch(s*.51,13.04+k,s,45,4)
      jewel(1.91*s,20.07,.6,1.21,10)})
    box(7,0,17.2,.28,3.96,2.69);break
 case 'abyss':
    mirror(s=>{fin(2.71*s,10.29,s,3.4,.82,22.5,4)
      fin(3.83*s,11.73,s,2.32,.68,45,3)
      box(6,s*4.51,13.22,.57,2.11,1.22)
      jewel(s*4.45,14.61,.71,1.1,12)
      for(let j=0;j<3;j++)box(4,s*(2.32-.33*j),13.3+2.63*j,.47,1.09,1.72,-22.5*s)})
    jewel(0,14.9,1.21,1.86,14);break
 case 'thunderbreak':
    mirror(s=>{
      for(let j of [-1,1]){box(0,s*4.45,17+2.77*j,2.15,1.22,7.09)
        box(4,s*4.45,17+2.77*j,2.27,.59,7.21);jewel(s*4.48,17+2.77*j,.69,7.35,10)}
      box(3,s*6.37,17,.77,3.82,5.68);box(11,s*6.75,17,.33,2.43,5.47)})
    box(5,0,17,2.6,.53,7.3);box(7,-.71,16,.47,2.26,7.34,-22.5);break
 case 'gravity_crusher':
    for(let i=0;i<8;i++){
      let a=i*Math.PI/4,x=4.65*Math.cos(a),y=16.44+4.65*Math.sin(a)
      box(0,x,y,1.44,1.44,4.21,i%2?0:45);box(4,x,y,.72,.72,4.42,45)
      box(12+i%4,Math.cos(a)*2.65,16.44+Math.sin(a)*2.65,.65,.65,6.45,45)
    }jewel(0,16.44,1.42,6.96,12);break
 case 'soulbreaker':
    mirror(s=>{fin(3.91*s,15.6,s,2.2,1.1,45,3)
      box(4,1.43*s,17.64,2.46,.44,5.89,22.5*s)
      box(7,1.45*s,16.72,.34,.74,5.91)
      box(2,2.3*s,15.24,1.79,.72,5.89,-22.5*s)
      box(9,4.34*s,19.73,.63,2.47,3.5,-22.5*s);jewel(3.65*s,18.24,1.11,4.44,10)})
    box(3,0,15,.98,.98,5.77,45);box(11,0,14.93,.32,.6,5.86);break
 case 'phantom_spear':
    mirror(s=>{fin(2.93*s,19.51,s,3.28,.84,45,5);fin(3.28*s,18.55,s,2.89,.57,45,2)
      jewel(s*2.4,21.32,.98,1.72,12);box(13,s*2.79,22.9,.32,2.37,1.07)
      box(4,s*.95,-4.91,.44,2.76,1.54,22.5*s)})
    jewel(0,23.34,1.01,1.72,10);break
 case 'stormpiercer':
    mirror(s=>{fin(2.5*s,20.69,s,4.57,.8,-45,4);fin(3.68*s,20.84,s,2.76,.56,45,12)
      box(9,s*3.68,23,.54,3.61,1.51,22.5*s);jewel(2.8*s,24.57,.87,1.24,13)
      box(4,1.06*s,-3.81,.72,2.74,1.32,22.5*s)})
    box(7,.47,25.88,.18,4,1.65);break
 case 'eclipse_spear':
    for(let i=0;i<8;i++){
      let a=i*Math.PI/4
      box(i%2?4:10,Math.cos(a)*4.41,20.16+Math.sin(a)*4.41,1,1,1.14,45)
    }
    mirror(s=>{fin(1.63*s,24.88,s,2.9,.66,45,3);etch(s*.46,26.06,s,45,5);fin(s*1.63,-3,s,2.52,.62,-45,4)})
    box(7,0,20.16,5.26,.19,2.74);box(12,0,20.16,.19,5.32,2.72);break
 }

 if(!mace)crystal(0,shoulder,spear?2.45:2.61,2.56,n)
 const form=(rotation,translation,s)=>({rotation,translation,scale:[s,s,s]})
 const tilt=mace?-27:-36,scale=spear?.49:mace?.63:.68,offset=(spear?4.6:mace?3:5.48)*scale
 const display={
    gui:form([12,155,tilt],[r(Math.sin(tilt*Math.PI/180)*-offset),r(-offset*Math.cos(tilt*Math.PI/180)),0],scale),
    ground:form([0,0,35],[0,2,0],.37),fixed:form([0,180,0],[0,-2.62,0],spear?.4:.58)
 }
 for(let s of [1,-1]){
   let hand=s===1?'right':'left'
   display['thirdperson_'+hand+'hand']=form([0,-85*s,1*s],[0,1.7,.8],spear?.91:.82)
   display['firstperson_'+hand+'hand']=form([0,-59*s,8*s],[1,1,-1],spear?.74:mace?.63:.72)
 }
 const model={gui_light:'front',textures:{skin:'fb_gems:item/'+id,particle:'#skin'},display,elements:parts}
 json('items/'+id+'.json',{model:{type:'minecraft:model',model:'fb_gems:item/'+id}})
 json('models/item/'+id+'.json',model)
 designs.push({id,name,tint,power,description,sound})
}
save('build/catalog.json',JSON.stringify(designs,null,2))
console.log('24 Eclipse weapons generated in '+pack)
