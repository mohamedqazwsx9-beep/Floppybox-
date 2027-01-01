package me.floppybox.voidkit;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.inventory.ItemStack;
import org.bukkit.event.*;
import io.papermc.paper.event.player.PlayerUntrackEntityEvent;
import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.util.Quaternion4f;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import me.floppybox.voidkit.ArmorPose.Part;

// Client-only cosmetics. Never mount a Bukkit entity or change the player's
// actual passenger list. The client handles all movement, including jumps.
final class Relief implements Listener {
    private final Map<UUID,Suit> suits=new HashMap<>();
    private final Map<Part,com.github.retrooper.packetevents.protocol.item.ItemStack> items=new EnumMap<>(Part.class);
    private static final Part[] PARTS=Part.values();
    private static Gear gear(Part part){
        return switch(part){
            case CROWN -> Gear.HELMET;
            case SHOULDERS -> Gear.CHESTPLATE;
            case BELT -> Gear.LEGGINGS;
            case LEFT,RIGHT -> Gear.BOOTS;
        };
    }
    Relief(){
        if(!PacketEvents.getAPI().isInitialized())throw new IllegalStateException("PacketEvents not initialized");
        for(Part part:PARTS){
            String name=gear(part)==Gear.BOOTS?"boot":part.name().toLowerCase(Locale.ROOT);
            ItemStack item=new ItemStack(Material.PAPER);
            item.editMeta(m->m.setItemModel(Gear.key("relief_"+name)));
            items.put(part,Objects.requireNonNull(SpigotConversionUtil.fromBukkitItemStack(item)));
        }
        // Check the actual server-version packet constructors without sending anything.
        for(Part part:PARTS){
            var pose=ArmorPose.at(part,false,1.8,0,0,0,0);
            new WrapperPlayServerEntityMetadata(1,metadata(part,pose,true));
        }
        new WrapperPlayServerSetPassengers(1,new int[]{2});
    }
    // Item Display metadata, Java 1.21.11. The mount follows the player every
    // rendered frame. Only rotations and local pose changes need updates.
    private List<EntityData<?>> metadata(Part part,ArmorPose t,boolean initial){
        var data=new ArrayList<EntityData<?>>(8);
        double y=Math.toRadians(-t.yaw())*.5, x=Math.toRadians(t.pitch())*.5;
        double cy=Math.cos(y),sy=Math.sin(y),cx=Math.cos(x),sx=Math.sin(x);
        var rotation=new Quaternion4f((float)(cy*sx),(float)(sy*cx),(float)(-sy*sx),(float)(cy*cx));
        if(!initial)data.add(new EntityData<>(8,EntityDataTypes.INT,0));
        if(initial)data.add(new EntityData<>(9,EntityDataTypes.INT,1));
        data.add(new EntityData<>(11,EntityDataTypes.VECTOR3F,new Vector3f(t.x(),t.y(),t.z())));
        data.add(new EntityData<>(12,EntityDataTypes.VECTOR3F,new Vector3f(t.scale(),t.scale(),t.scale())));
        data.add(new EntityData<>(13,EntityDataTypes.QUATERNION,rotation));
        if(initial){
            data.add(new EntityData<>(23,EntityDataTypes.ITEMSTACK,items.get(part)));
            data.add(new EntityData<>(24,EntityDataTypes.BYTE,(byte)0)); // NONE
        }
        return data;
    }
    private static void send(Player observer,com.github.retrooper.packetevents.wrapper.PacketWrapper<?> packet){
        PacketEvents.getAPI().getPlayerManager().sendPacket(observer,packet);
    }
    private final class Suit {
        final Player wearer;
        final Map<Part,Integer> ids=new EnumMap<>(Part.class);
        final Map<Part,ArmorPose> poses=new EnumMap<>(Part.class);
        final Set<Player> viewers=new HashSet<>();
        final int[] passengers, self;
        Location last;
        double phase,amplitude;
        @SuppressWarnings("deprecation")
        Suit(Player p,EnumSet<Part> parts){
            wearer=p;
            // Allocate through Paper so no ID can collide with a real entity.
            for(Part part:parts)ids.put(part,Bukkit.getUnsafe().nextEntityId());
            self=ids.entrySet().stream().filter(e->e.getKey().showToWearer()).mapToInt(Map.Entry::getValue).toArray();
            passengers=ids.values().stream().mapToInt(Integer::intValue).toArray();
        }
        void hide(Player q){
            if(viewers.remove(q)&&q.isOnline()){
                // Destroying just our IDs dismounts them client-side. Never clear
                // the entire list, which may contain a real passenger by now.
                send(q,new WrapperPlayServerDestroyEntities(q==wearer?self:passengers));
            }
        }
        void clear(){for(Player q:List.copyOf(viewers))hide(q);}
        boolean visible(Player q,Location here){
            return q.isOnline()&&q.hasResourcePack()&&q.getWorld()==wearer.getWorld()
                &&(q==wearer&&self.length>0||q!=wearer&&(wearer.isTrackedBy(q)&&q.canSee(wearer)&&q.getLocation().distanceSquared(here)<1024));
        }
        void attach(Player q,Location at){
            viewers.add(q);
            var anchor=new Vector3d(at.getX(),at.getY()+wearer.getHeight(),at.getZ());
            for(var entry:ids.entrySet()){
                if(q==wearer&&!entry.getKey().showToWearer())continue;
                int id=entry.getValue();
                send(q,new WrapperPlayServerSpawnEntity(id,Optional.of(UUID.randomUUID()),EntityTypes.ITEM_DISPLAY,
                    anchor,0,0,0,0,Optional.empty()));
                send(q,new WrapperPlayServerEntityMetadata(id,metadata(entry.getKey(),poses.get(entry.getKey()),true)));
            }
            send(q,new WrapperPlayServerSetPassengers(wearer.getEntityId(),q==wearer?self:passengers));
        }
        void follow(){
            Location here=wearer.getLocation();
            if(last==null||last.getWorld()!=here.getWorld()||last.distanceSquared(here)>16){
                clear();last=here;amplitude=phase=0;
            }
            double speed=wearer.isFlying()?0:Math.min(.38,Math.hypot(here.getX()-last.getX(),here.getZ()-last.getZ()));
            amplitude=amplitude*.6+Math.min(1,speed*4)*.4;phase+=speed*2.7;
            last=here;
            for(Player q:List.copyOf(viewers))if(!visible(q,here))hide(q);
            boolean crouch=wearer.getPose()==Pose.SNEAKING;
            for(Part part:ids.keySet()){
                ArmorPose pose=ArmorPose.at(part,crouch,wearer.getHeight(),wearer.getBodyYaw(),
                    here.getYaw(),here.getPitch(),Math.cos(phase)*amplitude);
                if(!pose.differs(poses.get(part)))continue;
                poses.put(part,pose);
                if(viewers.isEmpty())continue;
                var meta=metadata(part,pose,false);
                for(Player q:viewers)if(q!=wearer||part.showToWearer())send(q,new WrapperPlayServerEntityMetadata(ids.get(part),meta));
            }
            for(Player q:Bukkit.getOnlinePlayers())if(!viewers.contains(q)&&visible(q,here))attach(q,here);
        }
    }
    @EventHandler public void untrack(PlayerUntrackEntityEvent e){
        if(e.getEntity() instanceof Player p){
            Suit s=suits.get(p.getUniqueId());
            if(s!=null)s.hide(e.getPlayer());
        }
    }
    void forget(Player p){
        Suit s=suits.remove(p.getUniqueId());if(s!=null)s.clear();
        for(Suit other:suits.values())other.hide(p);
    }
    void close(){suits.values().forEach(Suit::clear);suits.clear();}
    String status(){return "attached | "+suits.size()+" suits | "+suits.values().stream().mapToInt(s->s.viewers.size()).sum()+" views";}
    void update(){
        for(Player p:Bukkit.getOnlinePlayers()){
            UUID id=p.getUniqueId();
            Suit s=suits.get(id);
            if(p.isInvisible()||p.isDead()||p.isSwimming()||p.isGliding()||p.isSleeping()||p.isRiptiding()
                ||p.isInsideVehicle()||!p.isEmpty()||p.getGameMode()==GameMode.SPECTATOR
                ||(p.getPose()!=Pose.STANDING&&p.getPose()!=Pose.SNEAKING)){
                if(s!=null){suits.remove(id);s.clear();}
                continue;
            }
            EnumSet<Part> parts=EnumSet.noneOf(Part.class);
            for(Part part:PARTS){
                Gear piece=gear(part);
                if(Gear.of(p.getInventory().getItem(piece.slot))==piece)parts.add(part);
            }
            if(s!=null&&!s.ids.keySet().equals(parts)){
                s.clear();suits.remove(id);s=null;
            }
            if(parts.isEmpty())continue;
            if(s==null){s=new Suit(p,parts);suits.put(id,s);}
            s.follow();
        }
    }
}
