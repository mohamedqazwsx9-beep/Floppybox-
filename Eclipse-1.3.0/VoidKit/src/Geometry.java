package me.floppybox.voidkit;

record Geometry(int x, int floor, int z) {
    // The shell is 7 blocks each way, with five clear blocks between the walls.
    static Geometry around(double x1,double y1,double z1,double x2,double y2,double z2){
        return new Geometry((int)Math.floor((x1+x2)/2), (int)Math.floor(Math.min(y1,y2))-1,
                (int)Math.floor((z1+z2)/2));
    }
    boolean fits(double a,double b,double c){
        return a>=x-1.7 && a<=x+2.7 && c>=z-1.7 && c<=z+2.7 && b>=floor+1 && b<=floor+4.2;
    }
    double slideX(double a){return Math.clamp(a,x-1.40,x+2.40);}
    double slideZ(double c){return Math.clamp(c,z-1.40,z+2.40);}
    boolean touches(double a,double b,double c){
        return a>x-3.3 && a<x+4.3 && c>z-3.3 && c<z+4.3 && b>floor-1.8 && b<floor+7;
    }
    boolean shell(int a,int b,int c){
        int d=Math.max(Math.abs(x-a), Math.max(Math.abs(floor+3-b),Math.abs(z-c)));
        return d==3;
    }
    boolean overlaps(Geometry g){
        return Math.abs(x-g.x)<7 && Math.abs(z-g.z)<7 && Math.abs(floor-g.floor)<7;
    }
    static double step(double remaining,int age,boolean pull){
        double speed=pull?0.98:1.75;
        return Math.min(Math.max(0,remaining),speed*Math.min(1,Math.min(.55+age*.16,.45+remaining/5)));
    }
}
