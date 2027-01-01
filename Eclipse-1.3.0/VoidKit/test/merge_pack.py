"""Merge the Armory namespace into an existing generated pack, preserving unrelated files."""
from pathlib import Path
import json, sys, zipfile, copy
base=Path('dist/fb_gems/resourcepack')
src=Path(sys.argv[1])
dest=Path(sys.argv[2])
assert src.resolve()!=dest.resolve()
with zipfile.ZipFile(src) as old:
    assert old.testzip() is None
    assert 'pack' in json.loads(old.read('pack.mcmeta'))
    extra={f.relative_to(base).as_posix():f for f in base.rglob('*') if f.is_file()}
    assert len(extra)==96 and all(k.startswith('assets/fb_gems/') for k in extra)
    assert len(set(old.namelist()))==len(old.namelist())
    with zipfile.ZipFile(dest,'w',zipfile.ZIP_DEFLATED) as result:
        for i in old.infolist():
            if i.filename not in extra:result.writestr(copy.copy(i),old.read(i))
        for name,f in extra.items():result.write(f,name)
    with zipfile.ZipFile(dest) as result:
        assert result.testzip() is None
        for k in old.namelist():
            if k not in extra:assert result.read(k)==old.read(k)
        for k,f in extra.items():assert result.read(k)==f.read_bytes()
        print('Pack verified,',len(extra),'weapon assets,',len(set(old.namelist())-set(extra)),'prior entries unchanged')

