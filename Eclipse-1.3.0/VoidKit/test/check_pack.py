"""Verify the exact deployed artwork inside a Falix download, without exposing other files."""
import sys
from pathlib import Path
from zipfile import ZipFile
from json import loads
pack=ZipFile(sys.argv[1])
assert pack.testzip() is None
assets=Path("dist/fb_void/resourcepack")
compared=0
for f in assets.rglob('*'):
    if not f.is_file(): continue
    local=f.read_bytes()
    remote=pack.read(f.relative_to(assets).as_posix())
    if f.name.endswith(('.json','.png.mcmeta')): assert loads(local)==loads(remote),f
    else: assert local==remote,f
    compared+=1
print('Void assets identical:',compared)
if len(sys.argv)>2:
    prev=ZipFile(sys.argv[2])
    old=[k for k in prev.namelist() if k.startswith(('assets/floppy/','assets/hilal/','assets/fb_sidebar/')) and not k.endswith('/')]
    print('Previous Floppy, Hilal and sidebar assets still present:',sum(k in pack.namelist() for k in old),'of',len(old))
    for k in old: assert k in pack.namelist(),k
    for name in ['default','uniform']:
        data=loads(pack.read('assets/minecraft/font/'+name+'.json'))
        assert sum('fb_sidebar:' in provider.get('file','') for provider in data['providers'])==9
    print('Both sidebar fonts have 9 custom glyphs')
