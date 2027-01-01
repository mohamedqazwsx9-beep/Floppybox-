package me.floppybox.voidkit;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import static me.floppybox.voidkit.Gear.label;

enum Relic {
    SHADOWFANG("Shadowfang",0x9E72FF,"Nightstep","Dash 4 blocks along solid ground.","entity.fox.teleport"),
    INFERNO_BLADE("Inferno Blade",0xFF5826,"Cinder arc","Scorch a close fan for 3 damage.","item.firecharge.use"),
    FROSTBITE("Frostbite",0x83E7FF,"Cold snap","Slow your target for 2.5 seconds.","block.glass.break"),
    VOIDFANG("Voidfang",0xA867EE,"Event horizon","Draw one rival toward you from 6 blocks.","block.respawn_anchor.deplete"),
    BLOODMOON("Bloodmoon",0xFB3359,"Red harvest","Recover 4 health on a direct kill.","entity.warden.heartbeat"),
    BLACKOUT("Blackout",0x847DF2,"Lights out","Blind a rival for 1.25 seconds.","entity.warden.sonic_charge"),
    SOLAR_EDGE("Solar Edge",0xFFBF35,"Daybreak","Send a 7-block wave of solar fire.","entity.blaze.shoot"),
    VENOM("Venom",0x8EE74E,"Viper bite","Poison a rival for 3 seconds.","entity.spider.hurt"),
    RIFTBLADE("Riftblade",0xFF6ACB,"Fold space","Blink 5 blocks across a clear lane.","entity.enderman.teleport"),
    WINDSLASHER("Windslasher",0x62F7CF,"Crosswind","Drive rivals back in a 5-block cone.","entity.breeze.shoot"),
    PHANTOM_EDGE("Phantom Edge",0x97BFFF,"Fade","Turn invisible for 3s. Gear stays visible.","entity.phantom.flap"),
    CELESTIAL("Celestial",0xFFF0AC,"Star mantle","Gain Resistance I for 3 seconds.","block.beacon.activate"),
    EXECUTIONER("Executioner",0xFF4850,"Last word","Deal 25% more below 30% health.","entity.ravager.attack"),
    HEXBLADE("Hexblade",0xE579FF,"Bad omen","Weaken a rival for 3 seconds.","entity.evoker.cast_spell"),
    ABYSS("Abyss",0x527FFF,"Undertow","Slow rivals in a 3-block pool for 3s.","block.conduit.activate"),
    THUNDERBREAK("Thunderbreak",0xFFDA65,"Skyfall","Shock nearby rivals for 3 damage.","entity.lightning_bolt.impact"),
    GRAVITY_CRUSHER("Gravity Crusher",0xCE85FF,"Collapse","Pull rivals toward your impact.","block.portal.trigger"),
    SOULBREAKER("Soulbreaker",0x37EBD9,"Sunder","Apply Weakness II for 2 seconds.","particle.soul_escape"),
    PHANTOM_SPEAR("Phantom Spear",0xA4FFD9,"Ghost lance","Pierce a 5-block lane for 3 damage.","item.trident.riptide_1"),
    STORMPIERCER("Stormpiercer",0x59BFFF,"Arc charge","Charge for 0.6s, then strike up to 7 blocks.","item.trident.thunder"),
    ECLIPSE_SPEAR("Eclipse Spear",0xFF8A61,"Corona","Burst for 3 damage within 3.5 blocks.","block.end_portal.spawn"),
    DAWNFOIL("Dawnfoil",0xFFA46F,"Sun guard","Halve one melee hit within 1.5s. Keep held.","item.shield.block"),
    FLYWHEEL("Flywheel",0x53E0B4,"Overdrive","Gain Speed II for 2s on a melee hit.","block.copper_bulb.turn_on"),
    NIGHTWATCH("Nightwatch",0xD699FF,"Star tracer","Reveal one rival within 6 blocks for 4s.","block.amethyst_block.resonate");

    static final Relic[] ALL=values();
    final String name,ability,description,sound,id;
    final int tint;
    final NamespacedKey model;
    private static final NamespacedKey TYPE=key("weapon"), SERIAL=key("serial");
    int price, seconds;
    double damage,impact;
    Relic(String name,int color,String ability,String description,String sound){
        this.name=name;this.tint=color;this.ability=ability;this.description=description;
        this.sound="minecraft:"+sound;id=name().toLowerCase(Locale.ROOT);model=key(id);
    }
    static NamespacedKey key(String id){return new NamespacedKey("fb_gems",id);}
    Material base(){
        return switch(this){
            case THUNDERBREAK,GRAVITY_CRUSHER,SOULBREAKER,FLYWHEEL -> Material.MACE;
            case PHANTOM_SPEAR,STORMPIERCER,ECLIPSE_SPEAR,NIGHTWATCH -> Material.NETHERITE_SPEAR;
            default -> Material.NETHERITE_SWORD;
        };
    }
    String trigger(){
        return switch(this){
            case BLOODMOON -> "Melee kill";
            case FROSTBITE,VENOM,BLACKOUT,HEXBLADE,EXECUTIONER,THUNDERBREAK,GRAVITY_CRUSHER,SOULBREAKER,FLYWHEEL -> "Melee hit";
            default -> "Sneak + right-click";
        };
    }
    void read(FileConfiguration cfg){
        String path="weapons."+id+".";
        price=cfg.getInt(path+"price");seconds=cfg.getInt(path+"cooldown");damage=cfg.getDouble(path+"damage");
        double fallback=switch(this){
            case ABYSS -> .5;
            case VOIDFANG,WINDSLASHER,GRAVITY_CRUSHER,NIGHTWATCH -> 1;
            case INFERNO_BLADE,ECLIPSE_SPEAR,PHANTOM_SPEAR,THUNDERBREAK -> 3;
            case SOLAR_EDGE -> 4;
            case STORMPIERCER -> 5;
            default -> 0;
        };
        impact=fallback==0?0:cfg.getDouble(path+"impact",fallback);
        if(!cfg.isInt(path+"price")||!cfg.isInt(path+"cooldown")||!Double.isFinite(impact)
                ||(fallback>0&&(impact<.25||impact>10))||price<1||price>10000||seconds<2||seconds>300||!Double.isFinite(damage)||damage<2||damage>20)
            throw new IllegalArgumentException("Invalid price, damage or cooldown for "+id);
    }
    ItemStack item(boolean preview){
        ItemStack stack=new ItemStack(base());
        stack.editMeta(m->{
            m.setItemModel(model);
            m.itemName(label(name,tint).decorate(TextDecoration.BOLD));
            List<Component> lines=new ArrayList<>();
            lines.add(label("✦ "+ability,tint));
            lines.add(label(description.replace("3 damage",java.math.BigDecimal.valueOf(impact).stripTrailingZeros().toPlainString()+" damage"),0xEEE8FF));
            lines.add(label(trigger()+"  •  "+seconds+"s cooldown",0xA9A1CC));
            lines.add(label(damage+" attack damage  /  PvP",0xA7CAE3));
            lines.add(label(preview?"◆ "+price+" Gems  ·  Review":"FLOPPYBOX   /   ECLIPSE",preview?0x51F7DB:0x9582DA));
            m.lore(lines);
            m.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
            m.addAttributeModifier(Attribute.ATTACK_DAMAGE,new AttributeModifier(key("strike"),damage-1,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
            double speed=base()==Material.MACE?-3.4:base()==Material.NETHERITE_SPEAR?-2.95:-2.4;
            m.addAttributeModifier(Attribute.ATTACK_SPEED,new AttributeModifier(key("tempo"),speed,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
            if(!preview){
                var data=m.getPersistentDataContainer();
                data.set(TYPE,PersistentDataType.STRING,id);
                data.set(SERIAL,PersistentDataType.STRING,UUID.randomUUID().toString());
            }
        });
        return stack;
    }
    static String serial(ItemStack item){
        if(item==null||item.getType().isAir())return null;
        return item.getPersistentDataContainer().get(SERIAL,PersistentDataType.STRING);
    }
    static Relic of(ItemStack item){
        if(item==null||item.getAmount()!=1||item.getType().isAir())return null;
        String id=item.getPersistentDataContainer().get(TYPE,PersistentDataType.STRING);
        if(id!=null&&serial(item)!=null)for(Relic w:ALL)
            if(w.id.equals(id)&&item.getType()==w.base()&&w.model.equals(item.getItemMeta().getItemModel()))return w;
        return null;
    }
}
