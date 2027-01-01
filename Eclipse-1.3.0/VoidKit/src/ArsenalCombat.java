package me.floppybox.voidkit;

import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;
import net.kyori.adventure.audience.Audience;
import static me.floppybox.voidkit.Gear.label;
import static me.floppybox.voidkit.Relic.*;

final class ArsenalCombat implements Listener {
    private final VoidKit plugin;
    private static final NamespacedKey GLOBAL=key("ability_gate");
    private record Pool(Player owner,Location at,int end){}
    private record Cast(Player p,Player q){ }
    private final List<Pool> pools=new ArrayList<>();
    private final Set<UUID> displaced=new HashSet<>();
    private final Map<UUID,Cast> magic=new HashMap<>();
    private final Set<Cast> successful=new HashSet<>();
    private final Set<EntityDamageByEntityEvent> executions=Collections.newSetFromMap(new WeakHashMap<>());
    private record Parry(String serial,int expires){}
    private final Map<UUID,Parry> parries=new HashMap<>();
    private int clock;
    private void reset(Player p){
        parries.remove(p.getUniqueId());
        pools.removeIf(z->z.owner==p);
    }
    @EventHandler public void quit(PlayerQuitEvent e){reset(e.getPlayer());}
    @EventHandler public void death(PlayerDeathEvent e){reset(e.getEntity());}
    @EventHandler public void change(PlayerChangedWorldEvent e){reset(e.getPlayer());}
    @EventHandler public void switchSlot(PlayerItemHeldEvent e){parries.remove(e.getPlayer().getUniqueId());}
    @EventHandler public void switchHand(PlayerSwapHandItemsEvent e){parries.remove(e.getPlayer().getUniqueId());}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void parry(EntityDamageByEntityEvent e){
        if(!direct(e)||e.getFinalDamage()<=0)return;
        Player defender=(Player)e.getEntity();
        Parry guard=parries.get(defender.getUniqueId());
        if(guard==null||clock>=guard.expires||Relic.of(hand(defender))!=DAWNFOIL
                ||!guard.serial.equals(Relic.serial(hand(defender)))||!rival(defender,(Player)e.getDamager()))return;
        parries.remove(defender.getUniqueId());
        e.setDamage(e.getDamage()*.5);
        fx.cast(defender,DAWNFOIL,defender.getLocation(),forward(defender));
    }
    private final Sparks fx=new Sparks();
    ArsenalCombat(VoidKit plugin){this.plugin=plugin;}
    private static ItemStack hand(Player p){return p.getInventory().getItemInMainHand();}
    private static void hint(Player p,Relic w,String s){((Audience)p).sendActionBar(label("✦ "+w.ability+"  ·  "+s,w.tint));}
    private static long remaining(Player p,Relic w){
        var data=p.getPersistentDataContainer();
        return Math.max(data.getOrDefault(w.model,PersistentDataType.LONG,0L),
            data.getOrDefault(GLOBAL,PersistentDataType.LONG,0L))-System.currentTimeMillis();
    }
    private static void spend(Player p,Relic w){
        long now=System.currentTimeMillis();
        var data=p.getPersistentDataContainer();
        data.set(GLOBAL,PersistentDataType.LONG,now+1800);
        data.set(w.model,PersistentDataType.LONG,now+w.seconds*1000L);
        hint(p,w,w.seconds+"s");
    }
    private boolean ready(Player p,Relic w,boolean tell){
        if(!VoidKit.eligible(p)||!plugin.guard.pvp(p.getLocation())){
            if(tell)hint(p,w,"PvP areas only");return false;
        }
        long left=remaining(p,w);
        if(left>0){if(tell)hint(p,w,((left+999)/1000)+"s");return false;}
        return true;
    }
    private boolean lane(Location a,Location b){
        if(a.getWorld()!=b.getWorld()||a.distanceSquared(b)>100)return false;
        Vector v=b.clone().subtract(a).toVector();
        int n=(int)Math.ceil(v.length()*2);
        for(int i=1;i<n;i++){
            Location l=a.clone().add(v.clone().multiply(i/(double)n));
            if(!plugin.guard.pvp(l)||Guard.pit(l)!=Guard.pit(a))return false;
        }
        return Guard.pit(a)==Guard.pit(b)&&plugin.guard.pvp(b);
    }
    private boolean rival(Player p,Player q){
        return plugin.rivals(p,q)&&lane(p.getLocation(),q.getLocation());
    }
    private List<Player> near(Player p,Location center,double reach,double cosine){
        if(!plugin.guard.pvp(center)||p.getWorld()!=center.getWorld()||p.getLocation().distanceSquared(center)>81)return List.of();
        List<Player> found=new ArrayList<>();
        Vector look=forward(p);
        for(Player q:center.getNearbyPlayers(reach)){
            Vector v=q.getLocation().subtract(center).toVector();
            if(q==p||v.lengthSquared()>reach*reach||Math.abs(v.getY())>2.6)continue;
            if(cosine>-1&&v.setY(0).normalize().dot(look)<cosine)continue;
            if(!rival(p,q)||!lane(center,q.getLocation()))continue;
            found.add(q);
            if(found.size()==6)break;
        }
        found.sort(Comparator.comparingDouble(q->q.getLocation().distanceSquared(center)));
        return found;
    }
    static Vector forward(Player p){Location l=p.getLocation();l.setPitch(0);return l.getDirection();}
    private static void potion(Player p,PotionEffectType effect,int ticks,int level){
        p.addPotionEffect(new PotionEffect(effect,ticks,level,false,false,true));
    }
    // Observe the actual damage event. A cancelled or immune hit grants no secondary effects.
    private boolean strike(Player p,Player q,double amount){
        if(!rival(p,q)||magic.containsKey(p.getUniqueId()))return false;
        Cast cast=new Cast(p,q);
        magic.put(p.getUniqueId(),cast);
        try{q.damage(amount,p);return successful.contains(cast);}
        finally{successful.remove(cast);magic.remove(p.getUniqueId());}
    }
    private boolean direct(EntityDamageByEntityEvent e){
        return e.getCause()==EntityDamageEvent.DamageCause.ENTITY_ATTACK&&e.getDamager() instanceof Player p
            &&e.getEntity() instanceof Player&&!magic.containsKey(p.getUniqueId());
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void execution(EntityDamageByEntityEvent e){
        if(!direct(e))return;
        Player p=(Player)e.getDamager(),q=(Player)e.getEntity();
        if(Relic.of(hand(p))==EXECUTIONER&&q.getHealth()<q.getAttribute(Attribute.MAX_HEALTH).getValue()*.3
            &&ready(p,EXECUTIONER,false)&&rival(p,q)){
            e.setDamage(e.getDamage()*1.25);executions.add(e);
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void melee(EntityDamageByEntityEvent e){
        if(!(e.getDamager() instanceof Player p)||!(e.getEntity() instanceof Player q)||e.getFinalDamage()<=0)return;
        Cast cast=magic.get(p.getUniqueId());
        if(cast!=null){if(cast.q==q)successful.add(cast);return;}
        if(!direct(e))return;
        Relic w=Relic.of(hand(p));
        if(w==null||!w.trigger().equals("Melee hit")||!ready(p,w,false)||!rival(p,q))return;
        if(w==EXECUTIONER&&!executions.remove(e))return;
        spend(p,w);
        Location hit=q.getLocation();
        fx.cast(p,w,hit,forward(p));
        switch(w){
            case FLYWHEEL -> potion(p,PotionEffectType.SPEED,40,1);
            case FROSTBITE -> potion(q,PotionEffectType.SLOWNESS,50,0);
            case VENOM -> potion(q,PotionEffectType.POISON,60,0);
            case BLACKOUT -> potion(q,PotionEffectType.BLINDNESS,25,0);
            case HEXBLADE -> potion(q,PotionEffectType.WEAKNESS,60,0);
            case SOULBREAKER -> potion(q,PotionEffectType.WEAKNESS,40,1);
            case GRAVITY_CRUSHER,THUNDERBREAK -> Bukkit.getScheduler().runTask(plugin,()->{
                if(!VoidKit.eligible(p)||p.getWorld()!=hit.getWorld()||p.getLocation().distanceSquared(hit)>36||!plugin.guard.pvp(p.getLocation()))return;
                for(Player other:near(p,hit,3.8,-1)){
                    if(other==q)continue;
                    if(strike(p,other,w.impact)&&w==GRAVITY_CRUSHER)push(p,other,hit,true);
                }
            });
            default -> {}
        }
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void kill(PlayerDeathEvent e){
        Player q=e.getEntity(),p=q.getKiller();
        if(p==null||Relic.of(hand(p))!=BLOODMOON||!ready(p,BLOODMOON,false)
           ||!(q.getLastDamageCause() instanceof EntityDamageByEntityEvent last)||!direct(last)||last.getDamager()!=p
           ||!plugin.guard.pvp(q.getLocation())||!lane(p.getLocation(),q.getLocation()))return;
        spend(p,BLOODMOON);
        p.heal(4);
        fx.cast(p,BLOODMOON,p.getLocation(),forward(p));
    }
    @EventHandler(priority=EventPriority.HIGH)
    public void interact(PlayerInteractEvent e){
        if(e.getHand()!=EquipmentSlot.HAND||!e.getAction().isRightClick()||!e.getPlayer().isSneaking()
            ||e.useItemInHand()==Event.Result.DENY||(e.getClickedBlock()!=null&&e.useInteractedBlock()==Event.Result.DENY))return;
        Relic w=Relic.of(e.getItem());
        if(w==null||!w.trigger().startsWith("Sneak"))return;
        e.setCancelled(true);activate(e.getPlayer(),w);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void interactPlayer(PlayerInteractEntityEvent e){
        if(e instanceof PlayerInteractAtEntityEvent||!(e.getRightClicked() instanceof Player)||e.getHand()!=EquipmentSlot.HAND||!e.getPlayer().isSneaking())return;
        Relic w=Relic.of(hand(e.getPlayer()));
        if(w==null||!w.trigger().startsWith("Sneak"))return;
        e.setCancelled(true);activate(e.getPlayer(),w);
    }
    private void activate(Player p,Relic w){
        if(!ready(p,w,true))return;
        Location from=p.getLocation();
        Vector dir=forward(p);
        boolean movement=w==SHADOWFANG||w==RIFTBLADE||w==PHANTOM_SPEAR;
        if(movement&&(displaced.contains(p.getUniqueId())||!walkable(p,from))){hint(p,w,"Clear ground needed");return;}
        if(w==NIGHTWATCH){
            var visible=near(p,from,6,.975);
            if(visible.isEmpty()){hint(p,w,"Aim at a rival");return;}
            Player victim=visible.getFirst();
            spend(p,w);
            if(strike(p,victim,w.impact)){
                potion(victim,PotionEffectType.GLOWING,80,0);
                fx.cast(p,w,victim.getLocation(),dir);
            }
            return;
        }
        if(w==VOIDFANG||w==WINDSLASHER){
            if(plugin.guard.blocked(p)||plugin.locked(p)){hint(p,w,"Movement locked");return;}
            List<Player> list=near(p,from,w==VOIDFANG?6:5,w==VOIDFANG?.96:.62);
            list.removeIf(q->plugin.locked(q)||plugin.guard.blocked(q));
            if(list.isEmpty()){hint(p,w,"Aim at a rival");return;}
            spend(p,w);fx.cast(p,w,from,dir);
            for(Player q:list){
                if(strike(p,q,w.impact))push(p,q,from,w==VOIDFANG);
                if(w==VOIDFANG)break;
            }
            return;
        }
        if(movement&&!path(p,from,dir,w==SHADOWFANG?4:5)){hint(p,w,"Lane blocked");return;}
        spend(p,w);
        fx.cast(p,w,from,dir);
        switch(w){
            case DAWNFOIL -> parries.put(p.getUniqueId(),new Parry(Relic.serial(hand(p)),clock+30));
            case SHADOWFANG,PHANTOM_SPEAR,RIFTBLADE -> dash(p,w,from,dir);
            case INFERNO_BLADE,ECLIPSE_SPEAR -> {
                for(Player q:near(p,from,w==INFERNO_BLADE?4:3.5,w==INFERNO_BLADE?.55:-1))strike(p,q,w.impact);
            }
            case SOLAR_EDGE,STORMPIERCER -> {
                String token=Relic.serial(hand(p));
                boolean storm=w==STORMPIERCER;
                Bukkit.getScheduler().runTaskLater(plugin,()->{
                    if(!same(p,token,from,2.5))return;
                    for(Player q:near(p,from,7,-1)){
                        Vector to=q.getLocation().subtract(from).toVector();
                        double along=dir.dot(to);
                        if(along<0||to.subtract(dir.clone().multiply(along)).setY(0).lengthSquared()>(storm?.81:2.25))continue;
                        strike(p,q,w.impact);
                        if(storm)break;
                    }
                },storm?12L:6L);
            }
            case PHANTOM_EDGE -> potion(p,PotionEffectType.INVISIBILITY,60,0);
            case CELESTIAL -> potion(p,PotionEffectType.RESISTANCE,60,0);
            case ABYSS -> pools.add(new Pool(p,from,clock+60));
            default -> {}
        }
    }
    private boolean same(Player p,String serial,Location from,double range){
        return VoidKit.eligible(p)&&p.getWorld()==from.getWorld()&&p.getLocation().distanceSquared(from)<=range*range
            &&serial.equals(Relic.serial(hand(p)))&&plugin.guard.pvp(p.getLocation())&&plugin.guard.pvp(from);
    }
    private boolean walkable(Player p,Location at){
        World w=at.getWorld();
        return !plugin.locked(p)&&!plugin.guard.blocked(p)&&!plugin.obstructed(at)&&!Guard.pit(at)&&plugin.guard.canEnter(at)
            &&w.isChunkLoaded(at.getBlockX()>>4,at.getBlockZ()>>4)&&at.getY()>w.getMinHeight()&&at.getY()<w.getMaxHeight()-2
            &&!p.collidesAt(at)&&at.getBlock().isPassable()&&!at.getBlock().isLiquid()&&at.clone().add(0,1,0).getBlock().isPassable()
            &&at.clone().subtract(0,.1,0).getBlock().getType().isSolid();
    }
    private boolean path(Player p,Location from,Vector dir,double length){
        for(int i=1;i<=Math.ceil(length*5);i++){
            Location pos=from.clone().add(dir.clone().multiply(Math.min(length,i*.2)));
            if(!walkable(p,pos))return false;
        }
        return true;
    }
    // Three grounded, cancellable steps. Never combine several pulls or move
    // someone through a boundary just because the original hit was legal.
    private void push(Player source,Player q,Location center,boolean pull){
        if(!VoidKit.eligible(q)||q.getWorld()!=center.getWorld()||!walkable(q,q.getLocation()))return;
        Vector v=center.toVector().subtract(q.getLocation().toVector()).setY(0);
        double length=pull?Math.min(2,v.length()-.92):2;
        if(length<.1||v.lengthSquared()<.01)return;
        v.normalize().multiply(pull?1:-1);
        Location start=q.getLocation();
        UUID id=q.getUniqueId();
        if(!path(q,start,v,length)||!displaced.add(id))return;
        new org.bukkit.scheduler.BukkitRunnable(){
            int step;
            public void run(){
                boolean more=false;
                try{
                    Location here=q.getLocation();
                    if(!rival(source,q)||here.getWorld()!=start.getWorld()||plugin.guard.blocked(source)
                        ||plugin.locked(source)||!walkable(q,here)||here.distanceSquared(start)>9)return;
                    Location next=start.clone().add(v.clone().multiply(length*(++step)/3.0));
                    Vector delta=next.toVector().subtract(here.toVector());
                    double distance=delta.length();
                    if(Math.abs(delta.getY())>.15||distance>1.3||distance<.01||!path(q,here,delta.normalize(),distance))return;
                    next.setYaw(here.getYaw());next.setPitch(here.getPitch());
                    more=q.teleport(next,PlayerTeleportEvent.TeleportCause.PLUGIN)&&step<3;
                }finally{
                    if(!more){displaced.remove(id);cancel();}
                }
            }
        }.runTaskTimer(plugin,1L,1L);
    }
    private void dash(Player p,Relic w,Location start,Vector dir){
        String serial=Relic.serial(hand(p));
        Set<UUID> hit=new HashSet<>();
        int steps=w==RIFTBLADE?1:w==SHADOWFANG?4:5;
        new org.bukkit.scheduler.BukkitRunnable(){
            int i;
            public void run(){
                Location now=p.getLocation();
                Location last=start.clone().add(dir.clone().multiply(i));
                double delta=w==RIFTBLADE?5:1;
                if(displaced.contains(p.getUniqueId())||!same(p,serial,last,.65)||!walkable(p,now)||!path(p,last,dir,delta)){cancel();return;}
                Location next=last.clone().add(dir.clone().multiply(delta));
                next.setYaw(now.getYaw());next.setPitch(now.getPitch());
                if(!p.teleport(next,PlayerTeleportEvent.TeleportCause.PLUGIN)){cancel();return;}
                if(w==PHANTOM_SPEAR)for(Player q:near(p,next,1.65,-1))if(hit.size()<4&&hit.add(q.getUniqueId()))strike(p,q,w.impact);
                if(++i==steps)cancel();
            }
        }.runTaskTimer(plugin,1L,1L);
    }
    void tick(){
        clock++;
        parries.values().removeIf(t->clock>=t.expires);
        fx.tick(clock);
        if(clock%4==0)for(Player p:Bukkit.getOnlinePlayers()){
            if(p.isDead()||!p.isOnline()||p.isInvisible())continue;
            Relic w=Relic.of(hand(p));if(w==null)continue;
            fx.aura(p,w,clock);
            if(clock%20==0&&p.isSneaking()&&remaining(p,w)>0)hint(p,w,((remaining(p,w)+999)/1000)+"s");
        }
        if(clock%10!=0)return;
        pools.removeIf(zone->{
            Player p=zone.owner;
            if(clock>zone.end||!VoidKit.eligible(p)||p.getWorld()!=zone.at.getWorld()||!plugin.guard.pvp(p.getLocation())
               ||!plugin.guard.pvp(zone.at)||p.getLocation().distanceSquared(zone.at)>81)return true;
            fx.pool(p,zone.at,clock);
            for(Player q:near(p,zone.at,3,-1)){
                if(q.hasPotionEffect(PotionEffectType.SLOWNESS)||!lane(zone.at,q.getLocation()))continue;
                if(strike(p,q,ABYSS.impact))potion(q,PotionEffectType.SLOWNESS,24,0);
            }
            return false;
        });
    }
}
