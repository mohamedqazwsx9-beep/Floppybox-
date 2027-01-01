package me.floppybox.voidkit;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import ch.njol.skript.variables.Variables;
import org.bukkit.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.*;
import net.kyori.adventure.audience.Audience;
import static me.floppybox.voidkit.Gear.label;

final class Armory implements Listener {
    private final VoidKit plugin;
    private final Map<UUID,Long> balances=new ConcurrentHashMap<>();
    private GemPlaceholder placeholder;
    private ArsenalCombat combat;
    Armory(VoidKit plugin){this.plugin=plugin;}
    void start(){
        plugin.saveDefaultConfig();
        for(Relic r:Relic.ALL){
            r.read(plugin.getConfig());
            if(Relic.of(r.item(false))!=r||Relic.of(r.item(true))!=null)throw new IllegalStateException(r.id);
        }
        if(Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")){
            try{
                GemPlaceholder hook=new GemPlaceholder(this);
                if(hook.register())placeholder=hook;
                else plugin.getLogger().warning("Placeholder prefix floppybox already registered.");
            }catch(RuntimeException|LinkageError failure){plugin.getLogger().warning("PlaceholderAPI unavailable: "+failure);}
        }
        combat=new ArsenalCombat(plugin);
        Bukkit.getPluginManager().registerEvents(combat,plugin);
        Bukkit.getPluginManager().registerEvents(this,plugin);
        Bukkit.getScheduler().runTaskTimer(plugin,()->{
            for(Player p:Bukkit.getOnlinePlayers())balances.put(p.getUniqueId(),wallet(p.getUniqueId()));
        },1L,10L);
        Bukkit.getScheduler().runTaskTimer(plugin,combat::tick,1L,1L);
        plugin.getLogger().info("Gem Armory verified "+Relic.ALL.length+"/"+Relic.ALL.length+". Sidebar "+(placeholder==null?"offline":"ready"));
    }
    void close(){
        for(Player p:Bukkit.getOnlinePlayers())if(p.getOpenInventory().getTopInventory().getHolder() instanceof Panel)p.closeInventory();
        if(placeholder!=null)placeholder.unregister();
        balances.clear();
    }
    void check(CommandSender to){
        int n=0;
        for(Relic r:Relic.ALL)if(Relic.of(r.item(false))==r&&Relic.of(r.item(true))==null)n++;
        ((Audience)to).sendMessage(label("Gem Armory "+n+"/"+Relic.ALL.length+" | Sidebar "+(placeholder==null?"off":"ready"),0x53FEDA));
    }
    @EventHandler public void quit(PlayerQuitEvent e){balances.remove(e.getPlayer().getUniqueId());}
    private static String key(UUID id){return "fbg::wallet::"+id;}
    private static long wallet(UUID id){
        Object raw=Variables.getVariable(key(id),null,false);
        if(raw==null)return 0;
        return raw instanceof Number n&&n.longValue()>=0&&n.doubleValue()==n.longValue()?n.longValue():-1;
    }
    String cached(UUID id){
        long value=Bukkit.isPrimaryThread()?wallet(id):balances.getOrDefault(id,0L);
        return value<0?"—":Long.toString(value);
    }
    private boolean safe(Player p){
        if(!p.isOnline()||p.isDead()||p.getGameMode()!=GameMode.SURVIVAL||!p.getWorld().getName().equals("boxpvp"))return false;
        Location l=p.getLocation();
        if(Math.abs(l.getBlockX())>12||Math.abs(l.getBlockZ())>12||l.getY()<101||l.getY()>=131)return false;
        Object tag=Variables.getVariable("floppycombat::"+p.getUniqueId(),null,false);
        return tag==null||(tag instanceof ch.njol.skript.util.Date expiry&&expiry.getTime()<=System.currentTimeMillis());
    }
    private static void tell(Player p,String msg){((Audience)p).sendMessage(label("◆  "+msg,0x63FFDF));}
    private static ItemStack icon(Material type,String name,int tint){
        ItemStack item=new ItemStack(type);item.editMeta(m->m.itemName(label(name,tint)));return item;
    }
    private static final class Panel implements InventoryHolder {
        final Inventory view;
        final UUID id;
        final Relic review;
        boolean busy;
        final int opened=Bukkit.getCurrentTick();
        Panel(Player p,Relic review){
            id=p.getUniqueId();this.review=review;
            view=Bukkit.createInventory(this,review==null?54:27,label(review==null?"✦  ECLIPSE   /   ARMORY":"◆  "+review.name,0x8651CB));
        }
        public Inventory getInventory(){return view;}
    }
    private static int index(int i){return i<21?10+(i/7)*9+i%7:39+i-21;}
    void shop(Player p,Relic review){
        if(!safe(p)){tell(p,"Visit spawn in Survival after combat.");return;}
        Panel panel=new Panel(p,review);
        Inventory inv=panel.view;
        for(int i=0;i<inv.getSize();i++)inv.setItem(i,icon(i%9==0||i%9==8?Material.PURPLE_STAINED_GLASS_PANE:Material.BLACK_STAINED_GLASS_PANE," ",0xDBCBFF));
        inv.setItem(4,icon(Material.DIAMOND,"◆  "+cached(panel.id)+" Gems",0x51F7DB));
        if(review==null){
            for(Relic w:Relic.ALL)inv.setItem(index(w.ordinal()),w.item(true));
            inv.setItem(49,icon(Material.ARROW,"Return to Gem Shop",0xDACBFF));
        }else{
            inv.setItem(13,review.item(true));
            inv.setItem(11,icon(Material.LIME_DYE,"Buy for "+review.price+" Gems",0x80F598));
            inv.setItem(15,icon(Material.RED_DYE,"Back to weapons",0xFF8092));
        }
        p.openInventory(inv);
    }
    // Insert one navigation button only in the existing Skript shop's unused panel.
    private boolean root(Player p,Inventory inv){
        return inv.getSize()==45&&p.hasMetadata("geShop")&&inv.getItem(31)!=null&&inv.getItem(31).getType()==Material.CLOCK
            &&p.getOpenInventory().getTopInventory().equals(inv)&&p.getOpenInventory().getTitle().contains("GEM SHOP");
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void open(InventoryOpenEvent e){
        Inventory inv=e.getInventory();
        if(inv.getSize()!=45||!(e.getPlayer() instanceof Player p)||!e.getView().getTitle().contains("GEM SHOP"))return;
        Bukkit.getScheduler().runTask(plugin,()->{
            if(root(p,inv)&&inv.getItem(33)!=null&&inv.getItem(33).getType()==Material.BLACK_STAINED_GLASS_PANE)
                inv.setItem(33,icon(Material.AMETHYST_SHARD,"✦  Eclipse Armory  ·  "+Relic.ALL.length+" weapons",0xCC93FF));
        });
    }
    @EventHandler(priority=EventPriority.HIGHEST)
    public void drag(InventoryDragEvent e){if(e.getInventory().getHolder() instanceof Panel)e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST)
    public void click(InventoryClickEvent e){
        if(!(e.getWhoClicked() instanceof Player p))return;
        Inventory top=e.getView().getTopInventory();
        int slot=e.getRawSlot();
        if(!(top.getHolder() instanceof Panel panel)){
            if(slot==33&&e.getClick()==ClickType.LEFT&&root(p,top)&&top.getItem(33)!=null&&top.getItem(33).getType()==Material.AMETHYST_SHARD){
                e.setCancelled(true);
                Bukkit.getScheduler().runTask(plugin,()->{if(root(p,top))shop(p,null);});
            }
            return;
        }
        e.setCancelled(true);
        if(panel.busy||!panel.id.equals(p.getUniqueId())||slot<0||slot>=top.getSize()||e.getClick()!=ClickType.LEFT||!e.getCursor().isEmpty())return;
        panel.busy=true;
        Bukkit.getScheduler().runTask(plugin,()->{
            if(!p.isOnline()||!p.getOpenInventory().getTopInventory().equals(top))return;
            panel.busy=false;
            if(panel.review==null){
                if(slot==49){p.closeInventory();p.performCommand("gemshop");return;}
                for(Relic r:Relic.ALL)if(index(r.ordinal())==slot){shop(p,r);return;}
            }else if(slot==15)shop(p,null);
            else if(slot==11&&Bukkit.getCurrentTick()-panel.opened>=5){
                panel.busy=true;p.closeInventory();
                buy(p,panel.review);
            }
        });
    }
    private void buy(Player p,Relic w){
        if(!safe(p)){tell(p,"Return to spawn after combat.");return;}
        UUID id=p.getUniqueId();
        int slot=p.getInventory().firstEmpty();
        if(slot<0||slot>=36){tell(p,"Free one inventory slot first.");return;}
        long before=wallet(id),after=before-w.price;
        if(before<0){tell(p,"Wallet unavailable. Purchase stopped.");return;}
        if(after<0){tell(p,"You need "+(w.price-before)+" more Gems.");return;}
        ItemStack item=w.item(false);
        String serial=Relic.serial(item);
        // No scheduling, commands or async inventory edits inside a purchase.
        Variables.setVariable(key(id),after,null,false);
        if(wallet(id)!=after){tell(p,"Wallet unavailable. Purchase stopped.");return;}
        try{
            p.getInventory().setItem(slot,item);
            if(!serial.equals(Relic.serial(p.getInventory().getItem(slot))))throw new IllegalStateException("Item not delivered");
        }catch(RuntimeException error){
            for(ItemStack stored:p.getInventory().getStorageContents())if(serial.equals(Relic.serial(stored)))return;
            Variables.setVariable(key(id),before,null,false);
            plugin.getLogger().log(java.util.logging.Level.SEVERE,"Armory purchase reversed "+id,error);
            tell(p,"Delivery failed. Gems returned.");return;
        }
        balances.put(id,after);
        plugin.getLogger().info("Gem purchase "+id+" "+w.id+" "+serial+" "+before+" -> "+after);
        tell(p,w.name+" received  •  "+after+" Gems left");
        p.playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,.65f,1.3f);
    }
}
