package me.floppybox.voidkit;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

// One bounded effects loop for auras, impact rings, charges and moving slashes.
final class Sparks {
    private record Burst(Player p,Relic w,Location at,Vector dir,int start){}
    private final List<Burst> bursts=new ArrayList<>();
    private final Map<Relic,Particle.DustOptions> dust=new EnumMap<>(Relic.class);
    private final Particle.DustOptions glint=new Particle.DustOptions(Color.WHITE,.54f);
    private int clock,budget;
    Sparks(){for(Relic w:Relic.ALL)dust.put(w,new Particle.DustOptions(Color.fromRGB(w.tint),.83f));}
    private void dot(Location at,Relic w,boolean hot){
        if(budget<=0)return;
        budget--;
        at.getWorld().spawnParticle(Particle.DUST,at,1,0,0,0,0,hot?glint:dust.get(w),false);
    }
    void aura(Player p,Relic w,int t){
        if(budget<=0||p.getGameMode()==GameMode.SPECTATOR||p.isInvisible())return;
        int n=w.ordinal();
        double a=t*(.066+.006*(n%7))*(n%2==0?1:-1);
        Vector aim=ArsenalCombat.forward(p);
        Vector side=new Vector(-aim.getZ(),0,aim.getX());
        Location h=p.getLocation().add(0,p.isSneaking()?.83:1.04,0)
            .add(aim.clone().multiply(.47)).add(side.clone().multiply(p.getMainHand()==org.bukkit.inventory.MainHand.RIGHT?.35:-.35));
        double r=.12+.05*Math.cos((n%5+1)*a);
        for(int i=0;i<2;i++){
            double b=a+i*Math.PI;
            double y=switch(n%7){
                case 0 -> .3*Math.sin(b);
                case 1 -> .4*Math.abs(Math.sin(b*1.5));
                case 2 -> .24*Math.cos(3*b);
                case 3 -> .12*Math.sin(b*4)+.14;
                case 4 -> .25*Math.sin(a+i);
                case 5 -> .36*Math.cos(2*b+i);
                default -> .27*Math.sin(2*b);
            };
            dot(h.clone().add(side.clone().multiply(r*Math.cos(b))).add(aim.clone().multiply(r*Math.sin(b))).add(0,y+.11*(n/7),0),w,false);
        }
    }
    void cast(Player p,Relic w,Location at,Vector dir){
        at.getWorld().playSound(at,w.sound,.62f,.84f+.04f*(w.ordinal()%11));
        if(bursts.size()<64)bursts.add(new Burst(p,w,at,dir,clock));
    }
    void pool(Player p,Location at,int t){
        for(int i=0;i<14;i++){
            double a=t*.03+Math.PI*i/7;
            dot(at.clone().add(3*Math.cos(a),.16,3*Math.sin(a)),Relic.ABYSS,false);
        }
    }
    void tick(int tick){
        clock=tick;budget=240;
        if(tick%2!=0)return;
        bursts.removeIf(b->{
            int age=clock-b.start;
            if(age>14||!b.p.isOnline()||b.p.getWorld()!=b.at.getWorld())return true;
            if(age==5||age==6){
                Sound accent=switch(b.w.base()){
                    case MACE -> Sound.BLOCK_ANVIL_LAND;
                    case NETHERITE_SPEAR -> Sound.ITEM_TRIDENT_RETURN;
                    default -> Sound.BLOCK_AMETHYST_BLOCK_CHIME;
                };
                b.at.getWorld().playSound(b.at,accent,.28f,.61f+.082f*(b.w.ordinal()%15));
            }
            if(budget<=0)return false;
            Relic w=b.w;
            double f=age/14.,a0=age*.2;
            Vector side=new Vector(-b.dir.getZ(),0,b.dir.getX());
            for(int i=0;i<10;i++){
                double a=a0+Math.PI*.2*i, r=.35+f*2.7;
                double x=r*Math.cos(a),z=r*Math.sin(a),y=.25;
                switch(w){
                    case SOLAR_EDGE,INFERNO_BLADE,WINDSLASHER -> {
                        double arc=(i-4.5)*(w==Relic.SOLAR_EDGE?.05:.18);
                        r=(w==Relic.SOLAR_EDGE?7:w==Relic.WINDSLASHER?5:4)*Math.min(1,f*2.25);
                        x=r*Math.sin(arc);z=r*Math.cos(arc);y=.92+.3*Math.sin(i*.6+f);
                    }
                    case STORMPIERCER -> {
                        z=age<12?.65:i*.78;x=.15*Math.cos(a*4);y=1+.22*Math.sin(a*4);
                    }
                    case SHADOWFANG,RIFTBLADE,PHANTOM_SPEAR,VOIDFANG -> {
                        x=.27*Math.sin(a);y=1+.5*Math.cos(a);
                        z=(w==Relic.VOIDFANG?6*(1-f):(w==Relic.SHADOWFANG?4:5)*Math.min(1,f*2))-.09*i;
                    }
                    case GRAVITY_CRUSHER,BLACKOUT,SOULBREAKER -> {
                        x=(1-f)*Math.cos(a)*2;z=(1-f)*Math.sin(a)*2;y=1+.5*Math.sin(a*3);
                    }
                    case THUNDERBREAK -> {if(i<4){x=.15*Math.sin(i+age);z=0;y=(1-f)*4+i*.32;}}
                    case DAWNFOIL -> {x=.72*Math.cos(a);y=1+.8*Math.sin(a);z=.52+.3*f;}
                    case FLYWHEEL -> {x=(.4+f)*Math.cos(2*a);z=(.4+f)*Math.sin(2*a);y=.2+f+.2*(i%2);}
                    case NIGHTWATCH -> {x=.55*Math.cos(a);z=.55*Math.sin(a);y=2.3-.45*f+.16*Math.cos(5*a);}
                    case ECLIPSE_SPEAR -> y=1+.6*Math.sin(a*2);
                    case ABYSS -> y=.12;
                    default -> {
                        x=.68*Math.cos(a);z=.68*Math.sin(a);y=(w==Relic.EXECUTIONER?1-f:f)*2+.22*Math.sin(a*3);
                    }
                }
                dot(b.at.clone().add(side.clone().multiply(x)).add(b.dir.clone().multiply(z)).add(0,y,0),w,(i+age)%7==0);
            }
            return false;
        });
    }
}
