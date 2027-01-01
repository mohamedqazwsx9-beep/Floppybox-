package me.floppybox.voidkit;

// Offsets in player space. Minecraft attaches passengers at the current
// height of the avatar. The host position never enters the model transform.
record ArmorPose(float x, float y, float z, float yaw, float pitch, float scale) {
    enum Part { CROWN, SHOULDERS, BELT, LEFT, RIGHT;
        boolean showToWearer(){return this==CROWN||this==SHOULDERS;}
    }
    static ArmorPose at(Part part, boolean crouch, double height, float bodyYaw, float headYaw, float headPitch, double stride) {
        double scale=height/(crouch?1.5:1.8);
        double side=0, forward=0, y, angle=Math.toRadians(bodyYaw);
        float yaw=bodyYaw, pitch=0;
        switch(part){
            case CROWN -> {
                // Tilt around the neck. The crouch offset follows the body.
                double tilt=Math.toRadians(headPitch), turn=Math.toRadians(headYaw);
                double lean=crouch?.17:0, nod=.16*Math.sin(tilt);
                y=(crouch?1.17:1.50)+.16*Math.cos(tilt);
                return new ArmorPose((float)(-scale*(lean*Math.sin(angle)+nod*Math.sin(turn))),
                    (float)(y*scale-height),(float)(scale*(lean*Math.cos(angle)+nod*Math.cos(turn))),
                    headYaw,headPitch,(float)scale);
            }
            case SHOULDERS -> {y=crouch?.99:1.29;forward=crouch?.12:0;}
            case BELT -> {y=crouch?.68:.79;forward=crouch?-.18:0;}
            case LEFT,RIGHT -> {
                double sign=part==Part.LEFT?-1:1;
                double swing=sign*stride;
                y=.19+.13*swing*swing;
                side=sign*.12;
                forward=.315*swing-(crouch?.11:0);
                pitch=(float)(-swing*34);
            }
            default -> throw new AssertionError(part);
        }
        return new ArmorPose((float)(scale*(side*Math.cos(angle)-forward*Math.sin(angle))),
            (float)(y*scale-height),(float)(scale*(side*Math.sin(angle)+forward*Math.cos(angle))),
            yaw,pitch,(float)scale);
    }
    boolean differs(ArmorPose old){
        return old==null||Math.abs(x-old.x)>.002||Math.abs(y-old.y)>.002||Math.abs(z-old.z)>.002
            ||Math.abs(yaw-old.yaw)>.6||Math.abs(pitch-old.pitch)>.6||Math.abs(scale-old.scale)>.001;
    }
}
