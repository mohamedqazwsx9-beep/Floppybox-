package me.floppybox.voidkit;

public final class GeometryTest {
    public static void main(String[] args){
        for(int x=-50;x<=50;x++)for(int z=-12;z<=12;z++){
            Geometry g=Geometry.around(x+.5,101,z-1.,x+.5,101,z+2.);
            assert g.fits(x+.5,101,z-1.);
            assert g.fits(x+.5,101,z+2.);
            assert !g.fits(x-1.71,101,z);
            assert !g.fits(x+.5,104.3,z);
            assert !g.fits(x+.5,100.95,z);
            assert g.touches(x+4,101,z+1);
            assert !g.touches(x+4.4,101,z);
            for(double delta : new double[]{-25,-1.8,0,2.7,30}){
                assert g.fits(g.slideX(x+delta),104.10,g.slideZ(z-delta));
                assert g.slideX(x+0.5)==x+0.5;
                assert g.slideZ(z+0.5)==z+0.5;
            }
            int count=0;
            for(int i=-4;i<=4;i++)for(int j=99;j<=107;j++)for(int k=-4;k<=4;k++)
                if(g.shell(x+i,j,z+k))count++;
            assert count==218 : count;
            assert g.overlaps(new Geometry(x-6,100,z));
            assert !g.overlaps(new Geometry(x+7,100,z));
            for(int dx:new int[]{-7,-6,0,6,7})for(int dy:new int[]{-7,-6,0,6,7})for(int dz:new int[]{-7,-6,0,6,7}){
                Geometry next=new Geometry(x+dx,100+dy,z+dz);
                boolean shared=Math.max(Math.abs(dx),Math.max(Math.abs(dy),Math.abs(dz)))<=6;
                assert g.overlaps(next)==shared&&next.overlaps(g)==shared;
            }
        }
        for(boolean pull:new boolean[]{false,true}){
            double left=pull?5.75:20;
            for(int tick=0;tick<22&&left>.12;tick++){
                double step=Geometry.step(left,tick,pull);
                assert step>0&&step<=left;
                left-=step;
            }
            assert left<=.12;
        }
        System.out.println("2,525 cage placements, 218 shell blocks each, motion caps and timing passed.");
    }
}
