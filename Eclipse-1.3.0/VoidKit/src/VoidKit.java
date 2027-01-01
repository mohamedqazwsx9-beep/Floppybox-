package me.floppybox.voidkit;

import java.util.*;
import io.papermc.paper.event.player.PlayerInventorySlotChangeEvent;
import org.bukkit.*;
import org.bukkit.command.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.player.*;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.*;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;
import org.bukkit.util.RayTraceResult;
import net.kyori.adventure.audience.Audience;
import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.*;

public final class VoidKit extends JavaPlugin implements Listener {
    private static final int CAGE_TIME=120, FIGHT_WINDOW=160;
    private static final Map<Gear,Integer> cooldown=Map.of(Gear.MACE,500,Gear.SWORD,160,Gear.SPEAR,240);
    private final Map<UUID,EnumMap<Gear,Integer>> timers=new HashMap<>();
    private record Fight(UUID other,int last){}
    private final Map<UUID,Fight> fights=new HashMap<>();
    private final List<Cage> cages=new ArrayList<>();
    private final Map<UUID,Motion> motions=new HashMap<>();
    private final Set<UUID> pendingGearChecks=new HashSet<>();
    private Armory armory;
    Guard guard;
    private Relief relief;
    private int tick;
    private static void reply(CommandSender p,String s){((Audience)p).sendMessage(text("✦ ",LIGHT_PURPLE).append(text(s,WHITE)));}
    private static void hint(Player p,String s){((Audience)p).sendActionBar(text("✦ "+s,LIGHT_PURPLE));}
    @Override public void onEnable(){
        guard=new Guard(this);
        if(Bukkit.getPluginManager().isPluginEnabled("Skript")){
            try{armory=new Armory(this);armory.start();}
            catch(RuntimeException|LinkageError failure){
                if(armory!=null)armory.close();
                armory=null;getLogger().log(java.util.logging.Level.SEVERE,"Invalid Gem Armory configuration",failure);
            }
        }
        for(Gear g:Gear.values())g.verify();
        Bukkit.getPluginManager().registerEvents(this,this);
        try{
            if(Bukkit.getPluginManager().isPluginEnabled("packetevents")){
                relief=new Relief();
                Bukkit.getPluginManager().registerEvents(relief,this);
                getLogger().info("Void 3D armor attachments ready. Five client-side displays verified.");
            }else getLogger().warning("PacketEvents missing. Showing animated armor layers only.");
        }catch(RuntimeException|LinkageError failure){disableRelief(failure);}
        Bukkit.getScheduler().runTaskTimer(this,this::update,1L,1L);
        Bukkit.getOnlinePlayers().forEach(this::queueGearCheck);
        getLogger().info("Void gear verified 8/8. Mending I, Unbreaking X and legacy upgrades passed. WorldGuard link "+(guard.ready()?"ready":"unavailable"));
    }
    @EventHandler public void join(PlayerJoinEvent e){queueGearCheck(e.getPlayer());}
    @EventHandler public void slotChange(PlayerInventorySlotChangeEvent e){
        if(Gear.legacy(e.getNewItemStack()))queueGearCheck(e.getPlayer());
    }
    // Check the final live contents after a transfer. Never restore an old event snapshot.
    private void queueGearCheck(Player p){
        UUID id=p.getUniqueId();
        if(!pendingGearChecks.add(id))return;
        Bukkit.getScheduler().runTask(this,()->{
            pendingGearChecks.remove(id);
            Player online=Bukkit.getPlayer(id);
            if(online==null)return;
            PlayerInventory inventory=online.getInventory();
            for(int i=0;i<inventory.getSize();i++){
                ItemStack current=inventory.getItem(i);
                if(Gear.upgrade(current))inventory.setItem(i,current);
            }
        });
    }
    private void disableRelief(Throwable failure){
        Relief old=relief;relief=null;
        if(old!=null)try{old.close();}catch(RuntimeException|LinkageError cleanup){failure.addSuppressed(cleanup);}
        getLogger().log(java.util.logging.Level.WARNING,"3D attachments unavailable. Animated armor remains active.",failure);
    }
    @Override public void onDisable(){
        for(Cage c:cages)c.close();
        cages.clear();motions.clear();
        if(armory!=null)armory.close();
        if(relief!=null)relief.close();
    }
    @Override public boolean onCommand(CommandSender who,Command command,String alias,String[] args){
        if(command.getName().equals("gemarmory")){if(who instanceof Player p&&armory!=null)armory.shop(p,null);return true;}
        if(!who.hasPermission("floppyvoid.admin"))return true;
        if(args.length==1&&args[0].equalsIgnoreCase("check")){
            for(Gear g:Gear.values())g.verify();
            World w=Bukkit.getWorld("boxpvp");
            boolean spawn=w!=null&&guard.pvp(new Location(w,0,101,0));
            boolean test=w!=null&&guard.pvp(new Location(w,-73,101,0));
            if(armory!=null)armory.check(who);
            reply(who,"Void gear 8/8 | Mending I + Unbreaking X | Upgrades 8/8 | WorldGuard "+guard.ready()+" | boxpvp "+(w!=null)+" | spawn PvP "+spawn+" | Hunt PvP "+test+" | cages "+cages.size()+" | 3D "+(relief==null?"off":relief.status()));return true;
        }
        if(args.length>2)return false;
        Player recipient=args.length==0?(who instanceof Player p?p:null):Bukkit.getPlayerExact(args[0]);
        if(recipient==null){reply(who,"Use /voidkit <online player> [piece]");return true;}
        List<Gear> selected=new ArrayList<>();
        for(Gear g:Gear.values())if(args.length<2||args[1].equalsIgnoreCase("all")||g.id().equalsIgnoreCase(args[1]))selected.add(g);
        if(selected.isEmpty())return false;
        int free=0;
        for(ItemStack item:recipient.getInventory().getStorageContents())if(item==null||item.getType().isAir())free++;
        if(free<selected.size()){reply(who,"Need "+selected.size()+" empty inventory slots. No items given.");return true;}
        ItemStack[] items=selected.stream().map(Gear::build).toArray(ItemStack[]::new);
        recipient.getInventory().addItem(items);
        reply(recipient,"Void gear received • "+selected.size()+" piece(s)");
        if(recipient!=who)reply(who,"Delivered "+selected.size()+" Void piece(s).");return true;
    }
    static boolean eligible(Player p){
        return p!=null&&p.isOnline()&&!p.isDead()&&!p.isInvulnerable()&&!p.isInsideVehicle()&&!p.isGliding()&&!p.isFlying()
            &&(p.getGameMode()==GameMode.SURVIVAL||p.getGameMode()==GameMode.ADVENTURE);
    }
    boolean rivals(Player p,Player q){
        if(!eligible(p)||!eligible(q)||p==q||!p.canSee(q)||!q.canSee(p)||p.getWorld()!=q.getWorld()||!p.hasLineOfSight(q))return false;
        var team=p.getScoreboard().getEntryTeam(p.getName());
        var main=Bukkit.getScoreboardManager().getMainScoreboard().getEntryTeam(p.getName());
        if(main!=null&&!main.allowFriendlyFire()&&main.hasEntry(q.getName()))return false;
        if(team!=null&&!team.allowFriendlyFire()&&team.hasEntry(q.getName()))return false;
        return guard.pvp(p.getLocation())&&guard.pvp(q.getLocation());
    }
    private Cage cage(Player p){for(Cage c:cages)if(c.member(p))return c;return null;}
    private Player attacker(Entity e){
        if(e instanceof Player p)return p;
        if(e instanceof Projectile a&&a.getShooter() instanceof Player p)return p;
        return null;
    }
    // Obsidian Lock restricts movement only. Leave hit validation to Paper,
    // region protections and combat listeners, including for outside players.
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void combat(EntityDamageByEntityEvent e){
        if(!(e.getEntity() instanceof Player b)||e.getFinalDamage()<=0)return;
        Player a=attacker(e.getDamager());
        if(a==null||a==b||!eligible(a)||!eligible(b))return;
        fights.put(a.getUniqueId(),new Fight(b.getUniqueId(),tick));
        fights.put(b.getUniqueId(),new Fight(a.getUniqueId(),tick));
    }
    private boolean click(Player p,Gear g){
        if(cage(p)!=null||motions.containsKey(p.getUniqueId())){hint(p,"Already using a Void power.");return false;}
        if(!guard.pvp(p.getLocation())){hint(p,"Void powers require a PvP area.");return false;}
        var map=timers.computeIfAbsent(p.getUniqueId(),id->new EnumMap<>(Gear.class));
        int left=map.getOrDefault(g,0)-tick;
        if(left>0){hint(p,g.lore[0]+" • "+((left+19)/20)+"s");return false;}
        if(g==Gear.MACE){
            Fight f=fights.get(p.getUniqueId());
            Player q=f==null||tick-f.last>FIGHT_WINDOW?null:Bukkit.getPlayer(f.other);
            if(!rivals(p,q)){hint(p,"Hit a nearby opponent first.");return false;}
            if(motions.containsKey(q.getUniqueId())||cage(q)!=null){hint(p,"Opponent is already in a Void power.");return false;}
            Cage c=new Cage(p,q,tick);
            if(!c.ready(guard,cages)){hint(p,"Use flat ground away from bystanders and safe zones.");return false;}
            try{c.render(tick);cages.add(c);}catch(RuntimeException error){c.close();hint(p,"Cannot open the lock here.");return false;}
            for(Player fighter:List.of(p,q))hint(fighter,"Obsidian Lock • 6s • Hits pass through");
            p.getWorld().playSound(p.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_CHIME,1f,.6f);
        }else if(g==Gear.SWORD){
            var eye=p.getEyeLocation();
            RayTraceResult ray=p.getWorld().rayTrace(eye,eye.getDirection(),7,FluidCollisionMode.NEVER,true,.25,
                e->e instanceof Player q&&q!=p&&eligible(q)&&p.canSee(q));
            if(ray==null||!(ray.getHitEntity() instanceof Player q)||!rivals(p,q)||p.getLocation().distanceSquared(q.getLocation())>49){
                hint(p,"Aim at an opponent within 7 blocks.");return false;
            }
            if(cage(q)!=null||motions.containsKey(q.getUniqueId())||p.getLocation().distanceSquared(q.getLocation())<2.25){
                hint(p,"Target is too close or busy.");return false;
            }
            if(guard.blocked(p)!=guard.blocked(q)){hint(p,"Cannot pull across the pit boundary.");return false;}
            motions.put(q.getUniqueId(),new Motion(q,p));hint(p,"Rift Grip");
            p.getWorld().playSound(eye,Sound.ENTITY_ENDERMAN_TELEPORT,.65f,1.5f);
        }else{
            if(guard.blocked(p)){hint(p,"No Escape • Dash blocked.");return false;}
            motions.put(p.getUniqueId(),new Motion(p,null));hint(p,"Starfall");
            p.getWorld().playSound(p.getLocation(),Sound.ENTITY_BREEZE_SHOOT,.7f,1.4f);
        }
        map.put(g,tick+cooldown.get(g));return true;
    }
    @EventHandler(priority=EventPriority.HIGHEST)
    public void use(PlayerInteractEvent e){
        if(e.getHand()!=EquipmentSlot.HAND||!e.getAction().isRightClick())return;
        Player p=e.getPlayer();
        if(e.getClickedBlock()!=null&&walls(e.getClickedBlock().getLocation())){e.setCancelled(true);return;}
        Gear g=Gear.of(e.getItem());
        if(g==null||!cooldown.containsKey(g)||!eligible(p))return;
        if(g==Gear.SPEAR&&!p.isSneaking())return;
        if(e.getClickedBlock()!=null&&(e.useInteractedBlock()==Event.Result.DENY||(!p.isSneaking()&&e.getClickedBlock().getType().asBlockType().isInteractable())))return;
        if(e.useItemInHand()==Event.Result.DENY)return;
        e.setCancelled(true);
        click(p,g);
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void entityClick(PlayerInteractEntityEvent e){
        if(e.getHand()!=EquipmentSlot.HAND||!(e.getRightClicked() instanceof Player)||e instanceof PlayerInteractAtEntityEvent)return;
        Player p=e.getPlayer();Gear g=Gear.of(p.getInventory().getItemInMainHand());
        if(!eligible(p)||g==null||!cooldown.containsKey(g)||(g==Gear.SPEAR&&!p.isSneaking()))return;
        e.setCancelled(true);click(p,g);
    }
    private final class Motion {
        final Player moving,caster;
        final Location start;
        final Vector direction;
        final boolean wasInPit;
        int age;
        Motion(Player moved,Player by){
            moving=moved;caster=by;start=moving.getLocation();direction=start.getDirection().normalize();
            wasInPit=Guard.pit(start);
        }
        boolean safe(Location l){
            if(l.getWorld()!=start.getWorld()||Guard.pit(l)!=wasInPit||!guard.canEnter(l))return false;
            if(l.getY()<l.getWorld().getMinHeight()||l.getY()+2>=l.getWorld().getMaxHeight())return false;
            if(!l.getWorld().isChunkLoaded(l.getBlockX()>>4,l.getBlockZ()>>4))return false;
            for(Cage c:cages)if(c.touches(l))return false;
            return true;
        }
        boolean advance(){
            boolean pull=caster!=null;
            Location here=moving.getLocation();
            if(!eligible(moving)||!safe(here)||age>=22||cage(moving)!=null)return false;
            if(pull&&(!rivals(caster,moving)||cage(caster)!=null||caster.getLocation().distanceSquared(here)>56.25))return false;
            Vector delta=pull?caster.getLocation().toVector().subtract(here.toVector()):direction.clone();
            double left=pull?Math.min(delta.length()-1.25,7-start.distance(here)):20-start.distance(here);
            if(left<=.12)return false;
            double step=Geometry.step(left,age,pull);
            Vector v=delta.normalize();
            for(double d=.1;d<step+.34;d+=.18){
                Location l=here.clone().add(v.clone().multiply(d));
                if(!safe(l)){step=Math.max(0,d-.35);break;}
                boolean collision=false;
                for(double x:new double[]{-.29,.29})for(double z:new double[]{-.29,.29})
                    for(double h:new double[]{.08,.94,1.76})if(!l.clone().add(x,h,z).getBlock().isPassable())collision=true;
                if(collision){step=Math.max(0,d-.2);break;}
            }
            if(step<.075)return false;
            moving.setVelocity(v.multiply(step));
            moving.getWorld().spawnParticle(Particle.REVERSE_PORTAL,here.clone().add(0,1,0),12,.22,.38,.22,.025);
            if(pull){
                Location a=caster.getEyeLocation().subtract(0,.35,0);
                Vector thread=here.clone().add(0,1,0).subtract(a).toVector();
                for(int i=1;i<12;i++){
                    double f=i/12.,phase=age*.8+f*10;
                    Location s=a.clone().add(thread.clone().multiply(f)).add(.1*Math.cos(phase),.12*Math.sin(phase),0);
                    a.getWorld().spawnParticle(Particle.END_ROD,s,1,0,0,0,0);
                }
            }else moving.getWorld().spawnParticle(Particle.END_ROD,here.clone().add(0,.9,0),3,.14,.3,.14,0);
            age++;return true;
        }
        void brake(){
            if(age>0&&eligible(moving)&&moving.getWorld()==start.getWorld()){
                Vector v=moving.getVelocity();
                moving.setVelocity(new Vector(0,Math.min(v.getY(),0),0));
            }
        }
    }
    boolean locked(Player p){return cage(p)!=null||motions.containsKey(p.getUniqueId());}
    boolean obstructed(Location at){for(Cage c:cages)if(c.touches(at))return true;return false;}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void glide(EntityToggleGlideEvent e){if(e.isGliding()&&e.getEntity() instanceof Player p&&cage(p)!=null)e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void mount(EntityMountEvent e){if(e.getEntity() instanceof Player p&&cage(p)!=null)e.setCancelled(true);}
    private boolean walls(Location l){
        for(Cage c:cages)if(c.world==l.getWorld()&&c.box.shell(l.getBlockX(),l.getBlockY(),l.getBlockZ()))return true;
        return false;
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void move(PlayerMoveEvent e){
        Location to=e.getTo();
        if(to==null||!e.hasChangedPosition())return;
        Player p=e.getPlayer();
        for(Cage c:cages){
            c.redirect(e);
            if(e.getTo()!=to)return;
        }
        Motion m=motions.get(p.getUniqueId());
        if(m==null)return;
        double max=m.caster==null?20:7;
        if(!m.safe(to)){motions.remove(p.getUniqueId());m.brake();e.setCancelled(true);return;}
        if(m.start.distanceSquared(to)>max*max){
            Vector v=to.toVector().subtract(m.start.toVector()).normalize().multiply(max);
            Location end=m.start.clone().add(v);end.setDirection(to.getDirection());
            if(m.safe(end))e.setTo(end);else e.setCancelled(true);
            motions.remove(p.getUniqueId());m.brake();
        }
    }
    @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)
    public void teleport(PlayerTeleportEvent e){
        Player p=e.getPlayer();
        if(e.getTo()==null)return;
        for(Cage c:cages){
            if(c.member(p)?!c.fits(e.getTo()):p.getGameMode()!=GameMode.SPECTATOR&&c.touches(e.getTo())){
                e.setCancelled(true);return;
            }
        }
        motions.remove(p.getUniqueId());
    }
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void breakBlock(BlockBreakEvent e){if(walls(e.getBlock().getLocation()))e.setCancelled(true);}
    @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true)
    public void place(BlockPlaceEvent e){if(walls(e.getBlock().getLocation()))e.setCancelled(true);}
    private void clean(Player p){
        UUID id=p.getUniqueId();
        fights.remove(id);fights.values().removeIf(f->f.other.equals(id));
        motions.remove(id);
        cages.removeIf(c->{if(!c.member(p))return false;c.close();return true;});
        if(relief!=null)relief.forget(p);
    }
    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void unload(org.bukkit.event.world.WorldUnloadEvent e){
        cages.removeIf(c->{if(c.world!=e.getWorld())return false;c.close();return true;});
    }
    @EventHandler public void quit(PlayerQuitEvent e){clean(e.getPlayer());}
    @EventHandler public void death(PlayerDeathEvent e){clean(e.getEntity());}
    @EventHandler public void changed(PlayerChangedWorldEvent e){clean(e.getPlayer());}
    private void update(){
        tick++;
        if(relief!=null)try{relief.update();}catch(RuntimeException|LinkageError failure){disableRelief(failure);}
        if(tick%200==0){
            timers.values().removeIf(map->map.values().stream().allMatch(end->end<=tick));
            fights.values().removeIf(f->tick-f.last>FIGHT_WINDOW);
        }
        for(Iterator<Cage> i=cages.iterator();i.hasNext();){
            Cage c=i.next();
            if(!c.intact()||tick-c.start>=CAGE_TIME||!guard.pvp(c.one.getLocation())||!guard.pvp(c.two.getLocation())||!eligible(c.one)||!eligible(c.two)||!c.containsOrCorrect(c.one)||!c.containsOrCorrect(c.two)){
                i.remove();c.close();
            }else try{c.render(tick);}catch(RuntimeException ex){i.remove();c.close();}
        }
        for(Iterator<Motion> i=motions.values().iterator();i.hasNext();){
            Motion m=i.next();if(!m.advance()){i.remove();m.brake();}
        }
        if(tick%3!=0)return;
        int frame=(tick/3)%16;
        for(Player p:Bukkit.getOnlinePlayers()){
            if(p.isDead()||p.getOpenInventory().getType()!=InventoryType.CRAFTING)continue;
            for(ItemStack item:p.getInventory().getArmorContents()){
                Gear g=Gear.of(item);
                if(g==null||g.slot==null)continue;
                // Edit the live stack in place. Never replace a piece from a previous tick.
                item.editMeta(meta->g.pulse(meta,frame));
            }
        }
    }
}
