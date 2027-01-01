package me.floppybox.voidkit;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.util.Vector;
import org.joml.Matrix4f;

// The obsidian shell is visual only. Both clients and Paper use the real terrain
// for footing, including when a player lands on or above Obsidian Lock.
final class Cage {
    final Player one,two;
    final World world;
    final Geometry box;
    final int start;
    private static final float POST=.65f;
    private final List<BlockDisplay> panels=new ArrayList<>(12);
    Cage(Player p,Player q,int tick){
        one=p;two=q;world=p.getWorld();start=tick;
        Location a=p.getLocation(),b=q.getLocation();
        Geometry g=Geometry.around(a.getX(),a.getY(),a.getZ(),b.getX(),b.getY(),b.getZ());
        // When cast mid-jump, anchor to ground if both players still fit.
        while(g.floor()>world.getMinHeight() &&
              !world.getBlockAt(a.getBlockX(),g.floor(),a.getBlockZ()).getType().isSolid() &&
              !world.getBlockAt(b.getBlockX(),g.floor(),b.getBlockZ()).getType().isSolid()){
            Geometry lower=new Geometry(g.x(),g.floor()-1,g.z());
            if(!lower.fits(a.getX(),a.getY(),a.getZ())||!lower.fits(b.getX(),b.getY(),b.getZ()))break;
            g=lower;
        }
        box=g;
    }
    boolean member(Player p){return p==one||p==two;}
    boolean fits(Location l){return l.getWorld()==world&&box.fits(l.getX(),l.getY(),l.getZ());}
    boolean touches(Location l){return l.getWorld()==world&&box.touches(l.getX(),l.getY(),l.getZ());}
    boolean ready(Guard guard,Collection<Cage> cages){
        if(!fits(one.getLocation())||!fits(two.getLocation())||box.floor()<world.getMinHeight()||box.floor()+6>=world.getMaxHeight())return false;
        for(Cage c:cages)if(world==c.world&&box.overlaps(c.box))return false;
        for(Player p:world.getPlayers())if(!member(p)&&p.getGameMode()!=GameMode.SPECTATOR&&touches(p.getLocation()))return false;
        for(int x=box.x()-3;x<=box.x()+3;x++)for(int z=box.z()-3;z<=box.z()+3;z++){
            if(!world.isChunkLoaded(x>>4,z>>4))return false;
            for(int y=box.floor();y<=box.floor()+6;y++)
                if(!guard.pvp(new Location(world,x,y,z)))return false;
            if(x>box.x()-3&&x<box.x()+3&&z>box.z()-3&&z<box.z()+3){
                Block support=world.getBlockAt(x,box.floor(),z);
                if(support.isPassable()||support.getCollisionShape().getBoundingBoxes().stream().noneMatch(b->b.getMaxY()>=.99))return false;
            }
        }
        return true;
    }
    boolean intact(){return panels.stream().allMatch(BlockDisplay::isValid);}
    private void panel(double x,double y,double z,float w,float h,float d){
        Location at=new Location(world,box.x()+x,box.floor()+y,box.z()+z);
        BlockDisplay display=world.spawn(at,BlockDisplay.class,e->{
            e.setPersistent(false);
            e.setGravity(false);
            e.setBrightness(new org.bukkit.entity.Display.Brightness(15,12));
            e.setInvulnerable(true);
            e.setBlock((h<.1f?Material.OBSIDIAN:Material.CRYING_OBSIDIAN).createBlockData());
            e.addScoreboardTag("fb_void_frame");
            e.setViewRange(.7f);
            e.setTransformationMatrix(new Matrix4f().scaling(w,h,d));
        });
        if(!display.isValid())throw new IllegalStateException("Frame display blocked");
        panels.add(display);
    }
    // Keep eye level clear so both sides can aim through the frame.
    private void rim(double y){
        for(float edge:new float[]{-3,4-POST}){
            panel(-3,y,edge,7,.25f,POST);
            panel(edge,y,-3+POST,POST,.25f,7-2*POST);
        }
    }
    void render(int tick){
        int age=tick-start;
        if(age==0){
            float[] edges={-3,4-POST};
            for(float x:edges)for(float z:edges)panel(x,1.25,z,POST,.05f,POST);
            rim(1);
        }else if(age==1){
            for(int i=0;i<4;i++){
                BlockDisplay d=panels.get(i);
                d.setInterpolationDelay(0);
                d.setInterpolationDuration(5);
                d.setTransformationMatrix(new Matrix4f().scaling(POST,4.75f,POST));
            }
        }else if(age==6)rim(6);
        if(age>6&&age%5==0)for(int i=0;i<4;i++){
            BlockDisplay d=panels.get(i);
            world.spawnParticle(Particle.REVERSE_PORTAL,d.getLocation().add(.32,(age%40)/8.0,.32),2,.15,.2,.15,.01);
        }
    }

    private Location inside(Location to){
        Location corrected=to.clone();
        corrected.setX(box.slideX(to.getX()));
        corrected.setZ(box.slideZ(to.getZ()));
        corrected.setY(Math.min(to.getY(),box.floor()+4.10));
        return corrected;
    }
    private void brake(Player p, Location to){
        double dy=to.getY()>box.floor()+4.2 ? -.18 : Math.min(p.getVelocity().getY(),0);
        p.setVelocity(new Vector(0,dy,0));
    }
    // Paper can coalesce very small moves, especially after correcting a wall hit.
    // Reconcile those here, without trusting a client-reported onGround flag.
    boolean containsOrCorrect(Player p){
        Location here=p.getLocation();
        if(fits(here))return true;
        if(!touches(here)||here.getY()<box.floor()+1)return false;
        Location corrected=inside(here);
        if(p.collidesAt(corrected)||!p.teleport(corrected))return false;
        brake(p,here);
        return true;
    }
    // Never hold a falling player at a virtual floor. Slide along walls, push
    // down off the roof, and release if the terrain beneath a fighter vanishes.
    void redirect(PlayerMoveEvent e){
        Player p=e.getPlayer();
        Location to=e.getTo(), from=e.getFrom();
        if(member(p)){
            if(fits(to)||to.getY()<box.floor()+1)return;
            Location corrected=inside(to);
            if(p.collidesAt(corrected)){
                corrected.setX(from.getX());corrected.setZ(from.getZ());
                corrected.setY(Math.min(from.getY(),to.getY()));
                if(p.collidesAt(corrected))return;
            }
            e.setTo(corrected);
            brake(p,to);
            return;
        }
        if(p.getGameMode()==GameMode.SPECTATOR||!touches(to)||touches(from))return;
        Location edge=to.clone();
        if(from.getY()>=box.floor()+7){
            double dx=to.getX()-box.x()-.5,dz=to.getZ()-box.z()-.5;
            if(Math.abs(dx)>=Math.abs(dz))edge.setX(box.x()+.5+Math.copySign(4.05,dx));
            else edge.setZ(box.z()+.5+Math.copySign(4.05,dz));
        }else if(from.getY()<=box.floor()-1.8){
            edge.setY(from.getY());
        }else{
            edge.setX(from.getX());edge.setZ(from.getZ());
        }
        // Never push through terrain.
        if(!p.collidesAt(edge)){
            e.setTo(edge);
            brake(p,to);
        }
    }
    void close(){
        if(panels.isEmpty())return;
        for(BlockDisplay panel:panels)panel.remove();
        panels.clear();
        if(!world.isChunkLoaded(box.x()>>4,box.z()>>4))return;
        world.spawnParticle(Particle.REVERSE_PORTAL,new Location(world,box.x()+.5,box.floor()+3,box.z()+.5),35,2,2,2,.04);
    }
}
