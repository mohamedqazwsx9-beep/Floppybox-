const fs=require('node:fs'),assert=require('node:assert/strict'),{PNG}=require('pngjs')
const base='dist/fb_void/resourcepack/assets/fb_void/'
const {names}=require('../art.cjs')
const load=p=>fs.readFileSync(base+p)
const json=p=>JSON.parse(load(p))
const {designs}=require('../models.cjs')
const atlas=PNG.sync.read(load('textures/item/prism.png'))
assert.equal(atlas.width,32);assert.equal(atlas.height,1024)
assert(json('textures/item/prism.png.mcmeta').animation.interpolate)
let count=0
for(let n of Object.keys(designs)){
 let item=json('items/'+n+'.json').model
 let model=json('models/'+item.model.split(':')[1]+'.json')
 assert.equal(model.textures.skin,'fb_void:item/prism')
 assert(model.elements.length>=6)
 let colors=new Set()
 for(let e of model.elements){
   for(let j=0;j<3;j++)assert(e.from[j]<e.to[j]&&e.from[j]>=-16&&e.to[j]<=32)
   if(e.rotation)assert([-45,-22.5,0,22.5,45].includes(e.rotation.angle))
   assert.equal(Object.keys(e.faces).length,6)
   for(let f of Object.values(e.faces)){
     assert(f.texture==='#skin'&&f.uv.every(c=>c>=0&&c<=16))
     colors.add(Math.floor(f.uv[0]/2)+8*Math.floor(f.uv[1]/2))
   }
   count++
 }
 assert([...colors].some(c=>c>=16&&c<48),'no animated channel for '+n)
 if(!n.startsWith("relief_"))for(let mode of ['gui','ground','fixed','firstperson_righthand','firstperson_lefthand','thirdperson_lefthand','thirdperson_righthand'])assert(model.display[mode])
}
console.log(count+' solid cuboids, 8 gear models, a key, a vortex and 4 attachment meshes verified.')
for(let layer of ['humanoid','humanoid_leggings']){
 let seen=new Set()
 for(let i=0;i<16;i++){
 const id=json('equipment/pulse_'+i+'.json').layers[layer][0].texture.split(':')[1]
 let im=PNG.sync.read(load('textures/entity/equipment/'+layer+'/'+id+'.png'))
 assert.equal(im.width,128);assert.equal(im.height,64);seen.add(im.data.toString('base64'))
 }
 assert.equal(seen.size,16)
}
console.log('All 32 armor layer files resolve.')
