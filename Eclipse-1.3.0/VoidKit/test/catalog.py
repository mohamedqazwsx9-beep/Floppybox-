"""Render the generated cuboids at an angle and check every mesh, material and shop price."""
from pathlib import Path
import numpy as np
from PIL import Image,ImageDraw,ImageFont
import json,yaml,math
base=Path('dist/fb_gems/resourcepack/assets/fb_gems')
catalog=json.loads(Path('build/catalog.json').read_text())
cfg=yaml.safe_load(Path('config.yml').read_text())['weapons']
assert list(cfg)==[r['id'] for r in catalog] and len(cfg)==24
assert len(set(r['sound'] for r in catalog))==24
models=set()
images=set()
W,H=1540,1520
board=Image.new('RGB',(W,H),'#0c0b1c')
pen=ImageDraw.Draw(board)
def text(x,y,s,px,c,anchor='lm',bold=False):
    f=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans'+('-Bold' if bold else '')+'.ttf',px)
    pen.text((x,y),s,font=f,anchor=anchor,fill=c)
text(60,55,'F L O P P Y B O X     /     G E M   S H O P',18,'#8EE8D9',bold=True)
text(57,114,'Eclipse Armory',54,'#F9F6FF',bold=True)
text(1478,116,'16 SWORDS     /     4 MACES     /     4 SPEARS',19,'#BEB4ED','rm',True)
def rot(axis,deg):
    a=math.radians(deg);c=math.cos(a);s=math.sin(a)
    M=np.eye(3);i,j={'x':(1,2),'y':(2,0),'z':(0,1)}[axis]
    M[i,i]=M[j,j]=c;M[i,j]=-s;M[j,i]=s
    return M
def render(parts,atlas):
    pts=[];faces=[]
    for p in parts:
        a=np.array(p['from']);b=np.array(p['to'])
        assert (a<b).all() and (a>=-16).all() and (b<=32).all()
        assert len(p['faces'])==6
        uv=p['faces']['north']['uv']
        assert min(uv)>=0 and max(uv)<=16
        corners=np.array([[x,y,z] for x in (a[0],b[0]) for y in (a[1],b[1]) for z in (a[2],b[2])])
        if 'rotation' in p:
            rotation=p['rotation'];o=np.array(rotation['origin'])
            corners=(corners-o)@rot(rotation['axis'],rotation['angle']).T+o
        corners=corners@(rot('z',-26)@rot('x',-13)@rot('y',-23)).T
        pts.extend(corners)
        for indices in [(0,2,6,4),(1,5,7,3),(0,1,3,2),(4,6,7,5),(0,4,5,1),(2,3,7,6)]:
            v=corners[list(indices)]
            normal=np.cross(v[1]-v[0],v[3]-v[0])
            normal/=np.linalg.norm(normal)
            if normal[2]<=.001:continue
            k=1 if not p.get('shade',True) else .62+.42*normal@np.array([-.36,.58,.72])
            faces.append((v,uv,k))
    pts=np.array(pts)
    S=540; zbuf=np.full((S,S),-1e4)
    rgb=np.zeros((S,S,4),dtype=np.uint8)
    size=500/max(np.ptp(pts,axis=0)[:2])
    mid=(pts.min(0)+pts.max(0))/2
    for v,uv,k in faces:
        v=(v-mid)*np.array([size,-size,size])+np.array([S/2,S/2,0])
        x,y=np.floor(v.min(0)[:2]).astype(int)
        r,b=np.ceil(v.max(0)[:2]).astype(int)
        Y,X=np.mgrid[y:b,x:r]
        ab=np.linalg.inv(np.array([v[1]-v[0],v[3]-v[0]])[:,:2].T)@np.array([X.ravel()-v[0,0],Y.ravel()-v[0,1]])
        u,t=ab.reshape(2,*X.shape)
        z=v[0,2]+u*(v[1,2]-v[0,2])+t*(v[3,2]-v[0,2])
        valid=(u>=0)&(u<1)&(t>=0)&(t<1)&(z>zbuf[Y,X])
        by,bx=Y[valid],X[valid]
        zbuf[by,bx]=z[valid]
        sx=((uv[0]+u[valid]*(uv[2]-uv[0]))*4).astype(int)
        sy=((uv[1]+t[valid]*(uv[3]-uv[1]))*4).astype(int)
        rgb[by,bx,:3]=np.clip(atlas[sy,sx,:3]*k,0,255)
        rgb[by,bx,3]=255
    return Image.fromarray(rgb).resize((216,216),Image.Resampling.LANCZOS)
total=0
for i,row in enumerate(catalog):
    key=row['id'];tint='#'+row['tint'];s=cfg[key]
    file=base/('textures/item/'+key+'.png')
    atlas=np.array(Image.open(file))
    assert atlas.shape==(1024,64,4) and not np.array_equal(atlas[:64],atlas[64:128])
    assert json.loads(Path(str(file)+'.mcmeta').read_text())['animation']['interpolate']
    model=json.loads((base/('models/item/'+key+'.json')).read_text())
    assert json.loads((base/('items/'+key+'.json')).read_text())['model']['model']=='fb_gems:item/'+key
    assert model['textures']['skin']=='fb_gems:item/'+key
    assert len(model['display'])==7
    parts=model['elements']
    assert 45<=len(parts)<=124, (key,len(parts))
    total+=len(parts)
    models.add(str([(el['from'],el['to'],el.get('rotation')) for el in parts]))
    images.add(file.read_bytes())
    slot=[*range(15),21,15,16,17,22,18,19,20,23].index(i)
    x,y=54+(slot%6)*241,175+(slot//6)*327
    w=228
    cx=x+w//2
    pen.rounded_rectangle((x,y,x+w,y+312),16,fill='#191730',outline='#342C52',width=2)
    pen.rounded_rectangle((cx-28,y+1,cx+28,y+4),2,fill=tint)
    im=render(parts,atlas)
    board.paste(im,(cx-108,y+6),im)
    text(cx,y+235,row['name'],20,'#FAF8FF','mm',True)
    text(cx,y+261,row['power'],16,tint,'mm')
    text(cx,y+289,str(s['price'])+' GEMS   /   '+str(s['cooldown'])+'s CD',14,'#B8B8D7','mm',True)
assert len(images)==len(models)==24
board.save('dist/Eclipse-Armory.png')
print(total,'cuboids, 24 unique meshes, animated atlases, powers, sound IDs and settings verified')

