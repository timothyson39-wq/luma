package studio.luma.fidget;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
public class Study{
 public static void main(String[] args)throws Exception{
    Surface f=new Surface();f.resetWater();f.studio();
    for(int k=0;k<8;k++){
      f.turn=.18f*k;f.phase=.54f*k;f.orb(280,k!=7);save(f,280,"o"+k);
    }
    for(int frame=0;frame<400;frame++){
      if(frame==52)f.start(-30,0);
      if(frame>=52&&frame<65)f.steer(-30+(frame-52)*15,0);
      if(frame==65)f.lift(1020,0);
      f.advance(1/60f,true,false);
      if(frame==50||frame==57||frame==67||frame==72||frame==78||frame==85||frame==100||frame==119||frame==135||frame==160||frame==200||frame==300){
        f.metal(336,true);save(f,336,String.format("m%03d",frame));
      }
    }
 }
 static void save(Surface f,int s,String name)throws Exception{
    BufferedImage img=new BufferedImage(s,s,BufferedImage.TYPE_INT_ARGB);
    img.setRGB(0,0,s,s,f.pixels,0,s);
    ImageIO.write(img,"png",new File(name+".png"));
 }
}
