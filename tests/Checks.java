package studio.luma.fidget;
import java.util.Random;
import static java.lang.Math.*;

public class Checks {
    static void require(boolean b,String why){if(!b)throw new AssertionError(why);}
    // Distance at which two kernel footprints cease to share a visible neck.
    static int pools(Motion f){
        int[] group=new int[f.N];
        int count=0;
        for(int i=0;i<f.N;i++){
            if(group[i]!=0)continue;
            group[i]=++count;
            boolean changed;
            do {
                changed=false;
                for(int j=0;j<f.N;j++)if(group[j]==count)
                    for(int k=0;k<f.N;k++)if(group[k]==0){
                        float dx=f.x[k]-f.x[j],dy=f.y[k]-f.y[j];
                        if(dx*dx+dy*dy<2450){group[k]=count;changed=true;}
                    }
            }while(changed);
        }
        return count;
    }
    static void inside(Motion f){
        for(int j=0;j<f.N;j++)
            require(hypot(f.x[j],f.y[j])<263.01,"fluid escaped or NaN");
    }
    static void gesture(int hz,int speed){
        Motion f=new Motion();f.resetWater();
        float dt=1f/hz;
        for(int j=0;j<hz;j++)f.advance(dt,true,false);
        f.start(-30,0);
        int frames=max(1,round(180f*hz/speed));
        int maxPools=1;
        for(int j=1;j<=frames;j++){
            f.steer(-30+180f*j/frames,0);f.advance(dt,true,false);
            maxPools=max(maxPools,pools(f));
        }
        f.lift(speed,0);
        int impacts=0;
        for(int j=0;j<hz*5;j++){
            f.advance(dt,true,false);inside(f);
            maxPools=max(maxPools,pools(f));
            if(f.impact>0)impacts++;
        }
        System.out.printf("%d Hz, %d units/s, peak %d pools, end %d, %d impacts%n",hz,speed,maxPools,pools(f),impacts);
        require(pools(f)==1,"no reunion");
        if(speed>=1000)require(maxPools>1&&impacts>0,"no splash");
        if(speed<=180)require(maxPools==1,"unexpected fragmentation");
    }
    public static void main(String[] args){
        for(int hz:new int[]{30,60,90})for(int speed:new int[]{155,510,1020,1850})gesture(hz,speed);
        Surface f=new Surface();f.studio();f.resetWater();
        Random rand=new Random(85);
        int bounces=0;
        for(int j=0;j<3600;j++){
            if(j%49==0){f.start(0,0);f.grab(0,0,2000,1000);}
            f.steer(rand.nextInt(600)-300,rand.nextInt(600)-300);
            if(j%49==30)f.lift(-2300,1000);
            f.advance(.012f,true,false);inside(f);
            f.advance(.016f,false,false);
            if(f.impact>0)bounces++;
            require(hypot(f.bx,f.by)<=205.01,"ball escaped");
            if(j%60==0){
                f.metal(336,j%120==0);f.metal(232,false);
                f.orb(132,j%120==0);
                for(int y=0;y<132;y++)for(int x=0;x<132;x++){
                    double d=hypot(x-65.5,y-65.5);
                    int alpha=f.pixels[132*y+x]>>>24;
                    if(d<65)require(alpha==255,"ball lost area");
                    if(d>=66)require(alpha==0,"ball deformed");
                }
            }
        }
        require(bounces>0,"expected ball collisions");
        System.out.println("Bounded stress test and round silhouette checks passed.");
    }
}
