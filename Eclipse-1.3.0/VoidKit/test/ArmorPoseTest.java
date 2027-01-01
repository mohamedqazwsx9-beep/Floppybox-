package me.floppybox.voidkit;

import me.floppybox.voidkit.ArmorPose.Part;

public final class ArmorPoseTest {
    static void same(double a,double b){
        if(!Double.isFinite(a)||Math.abs(a-b)>.00001)throw new AssertionError(a+" != "+b);
    }
    public static void main(String[] args){
        for(ArmorPose.Part part:ArmorPose.Part.values())
            assert part.showToWearer()==(part==ArmorPose.Part.CROWN||part==ArmorPose.Part.SHOULDERS);

        int n=0;
        for(double scale:new double[]{.5,1,1.5}){
            for(boolean crouch:new boolean[]{false,true}){
                double height=scale*(crouch?1.5:1.8);
                for(float yaw=-180;yaw<=180;yaw+=15){
                    double angle=Math.toRadians(yaw);
                    for(int tick=0;tick<80;tick++){
                        // Simulate changing feet position, including vertical movement
                        // between ticks, while the last received model transform stays put.
                        double stride=tick<40?Math.sin(tick*.6):0;
                        double feet=tick<40?101+1.25*Math.abs(Math.sin(tick*.31)):102+(tick-40)*.42;
                        for(Part part:Part.values()){
                            var pose=ArmorPose.at(part,crouch,height,yaw,yaw,0,stride);
                            double y=feet+height+pose.y();
                            double expected=switch(part){
                                case CROWN -> crouch?1.33:1.66;
                                case SHOULDERS -> crouch?.99:1.29;
                                case BELT -> crouch?.68:.79;
                                case LEFT,RIGHT -> .19+.13*stride*stride;
                            };
                            same(y,feet+expected*scale);
                            same(pose.scale(),scale);
                            same(pose.x()*Math.cos(angle)+pose.z()*Math.sin(angle),
                                (part==Part.LEFT?-.12:part==Part.RIGHT?.12:0)*scale);
                            assert !pose.differs(pose);
                            n++;
                        }
                    }
                }
            }
        }
        for(int pitch=-90;pitch<=90;pitch+=5){
            var crown=ArmorPose.at(Part.CROWN,false,1.8,90,0,pitch,0);
            same(Math.hypot(crown.y()+.30,crown.z()),.16);
        }
        System.out.println(n+" checks for attachment height, turn, scale, jump, crouch and flight passed.");
    }
}
