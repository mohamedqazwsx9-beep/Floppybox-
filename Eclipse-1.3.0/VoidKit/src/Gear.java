package me.floppybox.voidkit;
import net.kyori.adventure.text.TextComponent;

import org.bukkit.*;
import org.bukkit.attribute.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.*;
import static net.kyori.adventure.text.Component.text;
import java.util.*;

enum Gear {
    HELMET("Void Crown",Material.NETHERITE_HELMET,EquipmentSlot.HEAD),
    CHESTPLATE("Void Mantle",Material.NETHERITE_CHESTPLATE,EquipmentSlot.CHEST),
    LEGGINGS("Void Greaves",Material.NETHERITE_LEGGINGS,EquipmentSlot.LEGS),
    BOOTS("Void Treads",Material.NETHERITE_BOOTS,EquipmentSlot.FEET),
    SWORD("Void Reaver",Material.NETHERITE_SWORD,null,"Rift Grip","Right-click to pull a rival up to 7 blocks."),
    MACE("Void Eclipse",Material.MACE,null,"Obsidian Lock","Right-click during combat for a 7×7 cage.","Instant attack recharge."),
    SPEAR("Void Lance",Material.NETHERITE_SPEAR,null,"Starfall","Sneak + right-click to dash 20 blocks."),
    PICKAXE("Void Splitter",Material.NETHERITE_PICKAXE,null);
    final String name;
    final Material material;
    final EquipmentSlot slot;
    final String[] lore;
    Gear(String name,Material material,EquipmentSlot slot,String... lore){
        this.name=name;this.material=material;this.slot=slot;this.lore=lore;
    }
    static NamespacedKey key(String n){return new NamespacedKey("fb_void",n);}
    static final NamespacedKey MARK=key("piece");
    private static final NamespacedKey LOCK_V2=key("lock_v2");
    private static final NamespacedKey DURABILITY_V1=key("durability_v1");
    private static final Map<Enchantment,Integer> BASICS=Map.of(Enchantment.MENDING,1,Enchantment.UNBREAKING,10);
    String id(){return name().toLowerCase(Locale.ROOT);}
    static Component label(String s,int c){return text(s,TextColor.color(c)).decoration(TextDecoration.ITALIC,false);}
    void pulse(ItemMeta m,int frame){
        var e=m.getEquippable();
        e.setSlot(slot);e.setModel(key("pulse_"+frame));e.setEquipSound(Sound.INTENTIONALLY_EMPTY);
        m.setEquippable(e);
    }
    Map<Enchantment,Integer> enchants(){
        Map<Enchantment,Integer> levels=new HashMap<>(BASICS);
        levels.putAll(switch(this){
            case SWORD->Map.of(Enchantment.SHARPNESS,9,Enchantment.BREACH,3);
            case SPEAR->Map.of(Enchantment.SHARPNESS,7,Enchantment.LUNGE,4);
            case MACE->Map.of(Enchantment.BREACH,5,Enchantment.DENSITY,8);
            case PICKAXE->Map.of(Enchantment.EFFICIENCY,40,Enchantment.FORTUNE,10);
            default->Map.of(Enchantment.PROTECTION,10);
        });
        return levels;
    }
    ItemStack build(){
        ItemStack it=new ItemStack(material);
        ItemMeta m=it.getItemMeta();
        m.getPersistentDataContainer().set(MARK,PersistentDataType.STRING,id());
        m.getPersistentDataContainer().set(DURABILITY_V1,PersistentDataType.BYTE,(byte)1);
        m.setItemModel(key(id()));
        m.itemName(label("✦ ",0x87faff).append(label("Void ",0xb37aff).decorate(TextDecoration.BOLD))
            .append(label(name.substring(5),0xe8caff).decorate(TextDecoration.BOLD)));
        List<Component> details=new ArrayList<>();
        if(lore.length>0){
            details.add(label("✧ "+lore[0],0x64ecee));
            for(int i=1;i<lore.length;i++)details.add(label(lore[i],0xd0bde8));
        }
        details.add(label("FLOPPYBOX  /  VOID",0x916ac9));m.lore(details);
        m.setEnchantmentGlintOverride(false);
        if(slot!=null)pulse(m,0);
        if(this==MACE){
            m.getPersistentDataContainer().set(LOCK_V2,PersistentDataType.BYTE,(byte)1);
            // A custom modifier list replaces both base mace attributes.
            m.addAttributeModifier(Attribute.ATTACK_DAMAGE,new AttributeModifier(key("mace_damage"),5,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
            m.addAttributeModifier(Attribute.ATTACK_SPEED,new AttributeModifier(key("mace_speed"),36,AttributeModifier.Operation.ADD_NUMBER,EquipmentSlotGroup.MAINHAND));
        }
        it.setItemMeta(m);
        enchants().forEach(it::addUnsafeEnchantment);
        return it;
    }
    static Gear of(ItemStack item){
        if(item==null||item.getType().isAir())return null;
        String id=item.getPersistentDataContainer().get(MARK,PersistentDataType.STRING);
        if(id!=null)for(Gear g:values())if(g.material==item.getType()&&g.id().equals(id))return g;
        return null;
    }
    static boolean legacy(ItemStack item){
        Gear g=of(item);return g!=null&&(!item.getPersistentDataContainer().has(DURABILITY_V1)||g==MACE&&!item.getPersistentDataContainer().has(LOCK_V2));
    }
    // Merge the two enchantments in place once. A later grindstone use is intentional.
    static boolean upgrade(ItemStack item){
        if(!legacy(item))return false;
        return item.editMeta(meta->{
            if(of(item)==MACE&&!meta.getPersistentDataContainer().has(LOCK_V2)){
                List<Component> lines=meta.lore();
                if(lines!=null&&!lines.isEmpty()&&lines.getFirst() instanceof TextComponent t&&t.content().equals("✧ Emerald Lock")){
                    lines=new ArrayList<>(lines);lines.set(0,label("✧ Obsidian Lock",0x64ecee));meta.lore(lines);
                }
                meta.getPersistentDataContainer().set(LOCK_V2,PersistentDataType.BYTE,(byte)1);
            }
            if(meta.getPersistentDataContainer().has(DURABILITY_V1))return;
            BASICS.forEach((enchantment,level)->{
                if(meta.getEnchantLevel(enchantment)<level)meta.addEnchant(enchantment,level,true);
            });
            meta.getPersistentDataContainer().set(DURABILITY_V1,PersistentDataType.BYTE,(byte)1);
        });
    }
    void verify(){
        ItemStack x=build();
        var meta=x.getItemMeta();
        if(of(x)!=this||!key(id()).equals(meta.getItemModel())||!x.getEnchantments().equals(enchants()))
            throw new IllegalStateException("Void item test failed: "+id());
        if(x.getEnchantmentLevel(Enchantment.MENDING)!=1||x.getEnchantmentLevel(Enchantment.UNBREAKING)!=10||legacy(x))
            throw new IllegalStateException("Void durability test failed: "+id());
        // These are temporary stacks only. Never hand a self-test item to a player.
        if(this==MACE){
            ItemStack emerald=x.clone();
            emerald.editMeta(m->{
                m.getPersistentDataContainer().remove(LOCK_V2);
                var l=new ArrayList<>(m.lore());
                l.set(0,label("✧ Emerald Lock",0x64ecee));m.lore(l);
            });
            if(!upgrade(emerald)||!emerald.isSimilar(x)||upgrade(emerald))throw new IllegalStateException("Legacy mace migration failed");
        }
        ItemStack old=x.clone();
        old.editMeta(m->{
            m.getPersistentDataContainer().remove(DURABILITY_V1);
            m.removeEnchant(Enchantment.MENDING);
            m.addEnchant(Enchantment.UNBREAKING,3,true);
        });
        ItemStack stronger=old.clone();
        stronger.addUnsafeEnchantment(Enchantment.UNBREAKING,12);
        if(!upgrade(old)||!old.isSimilar(x)||upgrade(old)||!upgrade(stronger)
            ||stronger.getEnchantmentLevel(Enchantment.UNBREAKING)!=12
            ||stronger.getEnchantmentLevel(Enchantment.MENDING)!=1||upgrade(new ItemStack(material)))
            throw new IllegalStateException("Void legacy upgrade test failed: "+id());
        if(slot!=null&&(!key("pulse_0").equals(meta.getEquippable().getModel())||meta.getEquippable().getSlot()!=slot))throw new IllegalStateException("Void equipment test failed: "+id());
        if(this==MACE&&meta.getAttributeModifiers(Attribute.ATTACK_SPEED).stream().noneMatch(a->a.getAmount()==36))throw new IllegalStateException("Void mace speed test failed");
    }
}
