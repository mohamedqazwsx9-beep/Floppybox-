"""Exercise the actual drop-in archive, including item metadata and reward references."""
from pathlib import Path
import json,re,yaml,zipfile
D = Path('dist')
source = Path('src/Gear.java').read_text()
archive = zipfile.ZipFile(D/'VoidCrate.zip')
assert archive.testzip() is None and len(archive.namelist())==14
def config(k):
    return yaml.safe_load(archive.read("ExcellentCrates/objects/"+k+".yml"))
def stack(d):
    assert d['provider']=='vanilla' and d['amount']==1
    assert d['snbt']['data_version']==4671
    # Our SNBT generator only emits byte flags and doubles beyond JSON.
    return json.loads(re.sub(r'([0-9])[bd](?=[,}])',r'\1',d['snbt']['content']))
key,crate=config('key/void'),config('crate/void')
assert key['base']['virtual'] is False
assert stack(key['item']['item'])['components']['minecraft:item_model']=='fb_void:void_key'
assert crate['key_requirements']==dict(enabled=True,keys=dict(void=dict(amount=1)))
assert crate['rewards']['required_rewards']==1
assert crate['blocks']['positions']=={'minecraft:boxpvp':['0.0,105.0,-9.0,0.0,0.0']}
refs=crate['rewards']['reward_list']
assert len(refs)==8
seen=set()
for v in refs.values():
    obj=config('reward/void/'+v['reward_id'])
    assert obj['base']=={'weight':10} and obj['Rarity']=={'enabled':True,'rarity_id':'legendary'}
    assert not obj['commands']['enabled']
    (prize,)=obj['items']['item_list'].values()
    assert prize==obj['preview']['icon']
    item=stack(prize)
    c=item['components']
    part=c['minecraft:custom_data']['PublicBukkitValues']['fb_void:piece']
    assert v['reward_id']=='void_'+part and part not in seen
    seen.add(part)
    assert c['minecraft:item_model']=='fb_void:'+part
    assert c['minecraft:custom_data']['PublicBukkitValues']['fb_void:durability_v1']==1
    title='Void '+c['minecraft:item_name']['extra'][1]['text']
    assert f'{part.upper()}("{title}",Material.{item["id"].split(":")[1].upper()},' in source
    assert item['count']==1 and c['minecraft:enchantment_glint_override']==0
    slot={'helmet':'head','chestplate':'chest','leggings':'legs','boots':'feet'}.get(part)
    if slot:
        assert c['minecraft:equippable']['slot']==slot
        assert c['minecraft:equippable']['asset_id']=='fb_void:pulse_0'
    if part=='mace':
        assert {k['type']:k['amount'] for k in c['minecraft:attribute_modifiers']}=={'minecraft:attack_speed':36,'minecraft:attack_damage':5}
    line=next(l for l in source.splitlines() if ('default->' if slot else 'case '+part.upper()+'->') in l)
    basics=next(l for l in source.splitlines() if 'BASICS=Map.of' in l)
    enchants={'minecraft:'+k.lower():int(n) for k,n in re.findall(r'Enchantment\.(\w+),(\d+)',line+basics)}
    assert c['minecraft:enchantments']==enchants and len(enchants)>=3
    assert Path(D/'fb_void/resourcepack/assets/fb_void/items'/(part+'.json')).exists()
assert len(seen)==8
for n in archive.namelist():
    assert '..' not in n and n.startswith(('ExcellentCrates/objects/', 'CraftEngine/resources/fb_void/resourcepack/'))
    if n.startswith('CraftEngine/'):
        assert archive.read(n)==(D/n.split('/',2)[2]).read_bytes()
print("One physical key for one prize. Eight equally weighted items match Gear.java and their previews.")
