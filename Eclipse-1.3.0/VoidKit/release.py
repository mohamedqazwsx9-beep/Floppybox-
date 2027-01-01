"""Assemble the additive server archive and a separate art preview. Run after test.sh."""
from pathlib import Path
from zipfile import ZipFile, ZIP_DEFLATED
import hashlib, json, shutil, sys, yaml
dist=Path('dist')
out=Path(sys.argv[1]) if len(sys.argv)>1 else dist/'release'
out.mkdir(parents=True,exist_ok=True)
root=dist/'fb_gems'
def zipout(name):
    return ZipFile(out/name,'w',ZIP_DEFLATED)
def verify(name,n=None):
    with ZipFile(out/name) as test:
        assert test.testzip() is None
        assert not n or len(test.namelist())==n
        assert all(not Path(f).is_absolute() and '..' not in Path(f).parts for f in test.namelist())
with ZipFile(dist/'FloppyVoid.jar') as jar:
    assert jar.read('config.yml')==Path('config.yml').read_bytes()
    assert yaml.safe_load(jar.read('plugin.yml'))['version']=='1.3.0'
    assert all(int.from_bytes(jar.read(f)[6:8],'big')==65 for f in jar.namelist() if f.endswith('.class'))
with zipout('INSTALL-plugins.zip') as server:
    server.write(dist/'FloppyVoid.jar','plugins/FloppyVoid.jar')
    for f in sorted(root.rglob('*')):
        if f.is_file():server.write(f,'plugins/CraftEngine/resources/'+f.relative_to(dist).as_posix())
verify('INSTALL-plugins.zip',98)
with zipout('Eclipse-Art-Only.zip') as art:
    art.writestr('pack.mcmeta',json.dumps({'pack':{'description':'FloppyBox • Eclipse Armory','min_format':[75,0],'max_format':[75,0]}}))
    for f in sorted((root/'resourcepack').rglob('*')):
        if f.is_file():art.write(f,f.relative_to(root/'resourcepack').as_posix())
verify('Eclipse-Art-Only.zip',97)
with zipout('Source.zip') as source:
    for folder in ['src','test','scripts']:
        for f in sorted(Path(folder).glob('*')):
            if f.is_file():source.write(f,'VoidKit/'+str(f))
    for f in ('README.md','INSTALL.md','build.sh','test.sh','art.cjs','arsenal.cjs','models.cjs','crate.py','config.yml','plugin.yml','release.py'):
        source.write(f,'VoidKit/'+f)
verify('Source.zip')
shutil.copyfile('config.yml',out/'weapons-reference.yml')
shutil.copyfile('INSTALL.md',out/'INSTALL.md')
shutil.copyfile(dist/'Eclipse-Armory.png',out/'Eclipse-Armory.png')
catalog=json.loads(Path('build/catalog.json').read_text())
cfg=yaml.safe_load(Path('config.yml').read_text())['weapons']
guide=['# Eclipse Armory','', 'Open /gemshop at spawn in Survival and click the amethyst shard. Use /gemarmory for direct access. Buy with green dye or go back with red dye. Each purchase grants one physical item. Keep an empty slot.','', 'Sneak and right-click with the weapon in your main hand for active powers. Sneak while holding it to see the remaining cooldown. Hit and kill effects trigger automatically. Skill damage and benefits apply in legal player combat. A shared 1.8-second delay limits weapon chaining.','']
for i in [*range(15),21,15,16,17,22,18,19,20,23]:
    row=catalog[i]
    if i in (0,15,18):
        guide+=['## '+{0:'Swords',15:'Maces',18:'Spears'}[i],'','| Weapon | Gems | Base HP | Trigger | Power | Cooldown |','|---|---:|---:|---|---|---:|']
    w=cfg[row['id']]
    trig='Melee kill' if i==4 else 'Melee hit' if i in (2,5,7,12,13,15,16,17,22) else 'Active'
    guide+=[f"| {row['name']} | {w['price']} | {w['damage']} | {trig} | **{row['power']}**. {row['description']} | {w['cooldown']}s |"]
    if i in (21,22,23):guide+=['']
guide+=['The preview shows the actual generated meshes under sample lighting. Particle color, timing and brightness can vary by client. The rings and bolts are visual effects. They never light terrain, summon real lightning or replace world blocks.']
(out/'Weapons.md').write_text('\n'.join(guide)+'\n')
print('JAR SHA-256',hashlib.sha256((dist/'FloppyVoid.jar').read_bytes()).hexdigest())
print('Checked server archive, client preview, source archive and 24 weapon listings.')

