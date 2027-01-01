"""Build the additive ExcellentCrates 7.4.0 drop-in for Paper 1.21.11."""
from pathlib import Path
from uuid import uuid5, NAMESPACE_URL
from zipfile import ZipFile, ZIP_DEFLATED
import json
import yaml

DIST = Path("dist")
PACK = Path("fb_void/resourcepack/assets/fb_void")
CRATE_NAME = "<gradient:#9A59FC:#DBADFF:#61FAFF><bold>✦ ᴠᴏɪᴅ ᴄʀᴀᴛᴇ ✦</bold></gradient>"
KEY_NAME = CRATE_NAME.replace("ᴄʀᴀᴛᴇ", "ᴋᴇʏ")
SPOT = [0, 105, -9]
# Part, title, enchantments and lore match src/Gear.java. The native item
# grant pipeline keeps each actual prize independent of console dispatch.
PARTS = dict(
    helmet=("Crown", {"protection":10}, []),
    chestplate=("Mantle", {"protection":10}, []),
    leggings=("Greaves", {"protection":10}, []),
    boots=("Treads", {"protection":10}, []),
    sword=("Reaver", {"sharpness":9, "breach":3},
           ["Rift Grip", "Right-click to pull a rival up to 7 blocks."]),
    mace=("Eclipse", {"breach":5, "density":8},
          ["Obsidian Lock", "Right-click during combat for a 7×7 cage.", "Instant attack recharge."]),
    spear=("Lance", {"sharpness":7, "lunge":4},
           ["Starfall", "Sneak + right-click to dash 20 blocks."]),
    pickaxe=("Splitter", {"efficiency":40, "fortune":10}, []))
SLOTS = dict(helmet="head", chestplate="chest", leggings="legs", boots="feet")

def uid(name):
    return str(uuid5(NAMESPACE_URL, "floppybox/void/"+name))

def snbt(v):
    if isinstance(v, dict):
        return "{" + ",".join(snbt(k)+":"+snbt(val) for k,val in v.items()) + "}"
    if isinstance(v, list):
        return "[" + ",".join(map(snbt,v)) + "]"
    if isinstance(v, bool):
        return "1b" if v else "0b"
    if isinstance(v, float):
        return str(v) + "d"
    return json.dumps(v,ensure_ascii=False)

def vanilla(mat, model, **components):
    data = {"count":1,"id":"minecraft:"+mat}
    if model:
        components["item_model"]="fb_void:"+model
    if components:
        data["components"]={"minecraft:"+k:v for k,v in components.items()}
    return {"provider":"vanilla","snbt":{"content":snbt(data),"data_version":4671},"amount":1}

def label(text,color,**style):
    return dict(text=text,italic=False,color="#"+color,**style)

def prize(part):
    title, ench, lore = PARTS[part]
    lines=[]
    if lore:
        lines.append(label("✧ "+lore[0],"64ECEE"))
        lines.extend(label(x,"D0BDE8") for x in lore[1:])
    lines.append(label("FLOPPYBOX  /  VOID","916AC9"))
    props=dict(item_name=label("✦ ","87FAFF",extra=[label("Void ","B37AFF",bold=True),
                                                label(title,"E8CAFF",bold=True)]),
               custom_data={"PublicBukkitValues":{"fb_void:piece":part,"fb_void:durability_v1":True}},
               enchantments={"minecraft:"+k:v for k,v in dict(ench,mending=1,unbreaking=10).items()},
               lore=lines, enchantment_glint_override=False)
    if part in SLOTS:
        props["equippable"]=dict(slot=SLOTS[part],asset_id="fb_void:pulse_0",
                                 equip_sound="minecraft:intentionally_empty")
    if part=="mace":
        props["attribute_modifiers"]=[
            dict(id="fb_void:mace_"+att,type="minecraft:attack_"+att,
                 slot="mainhand",amount=amt,operation="add_value")
            for att,amt in [("damage",5.0),("speed",36.0)]]
    return vanilla("mace" if part=="mace" else "netherite_"+part,part,**props)

def timers():
    return {k:dict(enabled=False,mode="DAILY",value=0) for k in ("global","individual")}

def reward(part):
    return dict(base=dict(weight=10.0),
                preview=dict(name="<aqua>✦ <light_purple><bold>Void "+PARTS[part][0]+"</bold>",
                             lore=["<gray>One of eight Void pieces"],icon=prize(part),use_item_data=True),
                broadcast=dict(enabled=False),
                commands=dict(enabled=False,give_mode="NORMAL",iterations=1),
                items=dict(item_list={uid("item/"+part):prize(part)}),cooldown=timers(),
                limit={"enabled":False,"global":dict(enabled=False,amount=0),
                       "individual":dict(enabled=False,amount=0),
                       "alternative":dict(enabled=False,reward_id=dict(namespace="none",value="none"))},
                Rarity=dict(enabled=True,rarity_id="legendary"))

def configs():
    yield "key/void.yml",dict(base=dict(virtual=False),
        display=dict(name=KEY_NAME,lore=["<gray>Unlocks the <light_purple>Void Crate <gray>at spawn.",
                                       "<aqua>One key <dark_gray>✦ <white>One piece"]),
        item=dict(item=vanilla("trial_key","void_key",enchantment_glint_override=False),
                  stackable=True,inherit_display_settings=True))
    yield "crate/void.yml",dict(base=dict(permission_required=False),
        display=dict(name=CRATE_NAME,lore=["<gray>One of eight <light_purple>Void <gray>pieces"]),
        item=dict(item=vanilla("ender_chest","singularity"),item_stackable=True,use_display=True),
        opening=dict(enabled=True,opening_commands=[]),
        hologram=dict(enabled=True,text=["%crate_name%",
            "<aqua>1 Void Key <dark_gray>✦ <white>1 of 8 pieces",
            "<light_purple>Left-click <gray>preview  <dark_gray>•  <aqua>Right-click <gray>open"],
            offset=dict(x=0.0,y=1.85,z=0.0,pitch=0.0,yaw=0.0),
            settings=dict(billboard="VERTICAL",shadow=True,see_through=False,scale=0.82,
                          line_width=250,text_opacity=255,background_color=dict(red=9,green=5,blue=24,alpha=95))),
        cooldowns=timers(),animation=dict(enabled=True,profile="csgo_animation:default"),
        key_requirements=dict(enabled=True,keys=dict(void=dict(amount=1))),
        preview=dict(enabled=True,config="inventory:default"),
        rewards=dict(required_rewards=1,reward_list={
            uid("reward/"+p):dict(reward_id="void_"+p) for p in PARTS}),
        selective_rewards=dict(enabled=False),
        blocks=dict(positions={"minecraft:boxpvp":[",".join(str(float(n)) for n in SPOT+[0,0])] }))
    for part in PARTS:
        yield "reward/void/void_"+part+".yml",reward(part)

if __name__=="__main__":
    with ZipFile(DIST/"VoidCrate.zip","w",ZIP_DEFLATED) as out:
        for path, obj in configs():
            data=yaml.safe_dump(obj,sort_keys=False,allow_unicode=True,width=10000)
            assert yaml.safe_load(data)==obj
            out.writestr("ExcellentCrates/objects/"+path,data)
        for obj in ["singularity","void_key"]:
            for name in ["items/"+obj+".json","models/item/solid_"+obj+".json"]:
                out.write(DIST/PACK/name, "CraftEngine/resources/"+str(PACK/name))
    print("VoidCrate.zip • 1 physical key, 1 crate, 8 rewards, 4 model files")
