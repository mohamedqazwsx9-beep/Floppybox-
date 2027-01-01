package me.floppybox.voidkit;

import java.lang.reflect.*;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

// Bind WorldGuard's public API once, without bundling or shadowing its classes.
final class Guard {
    private final VoidKit plugin;
    private Method adapt, test;
    private Object query, flags, entry;
    private boolean ready;
    Guard(VoidKit plugin) {
        this.plugin=plugin;
        Plugin wg=plugin.getServer().getPluginManager().getPlugin("WorldGuard");
        if(wg==null||!wg.isEnabled()){unavailable("missing WorldGuard");return;}
        try {
            ClassLoader l=wg.getClass().getClassLoader();
            String worldguard="com.sk89q.worldguard.";
            Class<?> core=l.loadClass(worldguard+"WorldGuard");
            Object instance=core.getMethod("getInstance").invoke(null);
            Object platform=core.getMethod("getPlatform").invoke(instance);
            Object container=platform.getClass().getMethod("getRegionContainer").invoke(platform);
            query=container.getClass().getMethod("createQuery").invoke(container);
            adapt=l.loadClass("com.sk89q.worldedit.bukkit.BukkitAdapter").getMethod("adapt",Location.class);
            Class<?> state=l.loadClass(worldguard+"protection.flags.StateFlag");
            flags=Array.newInstance(state,1);
            entry=Array.newInstance(state,1);
            Array.set(entry,0,l.loadClass(worldguard+"protection.flags.Flags").getField("ENTRY").get(null));
            Array.set(flags,0,l.loadClass(worldguard+"protection.flags.Flags").getField("PVP").get(null));
            test=query.getClass().getMethod("testState",adapt.getReturnType(),
                l.loadClass(worldguard+"protection.association.RegionAssociable"),flags.getClass());
            ready=true;
        }catch(ReflectiveOperationException|RuntimeException|LinkageError e){unavailable(e.toString());}
    }
    void unavailable(String why){
        ready=false;
        plugin.getLogger().warning("Void PvP powers disabled. WorldGuard check failed: "+why);
    }
    boolean ready(){return ready;}
    boolean pvp(Location at) {
        World w=at.getWorld();
        if(!ready||!w.getName().equals("boxpvp")||!Boolean.TRUE.equals(w.getGameRuleValue(org.bukkit.GameRules.PVP))||!w.getWorldBorder().isInside(at))return false;
        int x=at.getBlockX(),y=at.getBlockY(),z=at.getBlockZ();
        if(Math.abs(x)<=12&&Math.abs(z)<=12&&y>=101&&y<=130)return false;
        try{return Boolean.TRUE.equals(test.invoke(query,adapt.invoke(null,at),null,flags));}
        catch(ReflectiveOperationException|RuntimeException e){unavailable(e.toString());return false;}
    }
    boolean canEnter(Location at){
        if(!pvp(at))return false;
        try{return Boolean.TRUE.equals(test.invoke(query,adapt.invoke(null,at),null,entry));}
        catch(ReflectiveOperationException|RuntimeException e){unavailable(e.toString());return false;}
    }
    static boolean pit(Location l){
        int x=l.getBlockX(),y=l.getBlockY(),z=l.getBlockZ();
        return l.getWorld().getName().equals("boxpvp")&&Math.abs(x)<=5&&y>=89&&y<=100&&z>=-47&&z<=-36;
    }
    boolean blocked(Player p){return p.getScoreboardTags().contains("fb_noescape")||pit(p.getLocation());}
}
