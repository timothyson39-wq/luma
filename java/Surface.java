package studio.luma.fidget;

import static java.lang.Math.*;

/** Software shading shared with the browser. All storage is allocated once. */
final class Surface extends Motion {
    final int G=153;
    final float[] nearField=new float[G*G],depth=new float[G*G];
    final int[] env=new int[256*256];
    final int[] pixels=new int[384*384];
    int rgb(float red,float green,float blue){
        return 0xff000000|((int)min(255,max(0,red))<<16)|((int)min(255,max(0,green))<<8)|(int)min(255,max(0,blue));
    }
    float sq(float a){return a*a;}
    float line(float a){return 1/(1+a*a);}
    float bell(float a){return sq(max(0,1-a*a));}
    void studio(){
        // Environment reflected by the local surface normal. The narrow strips
        // should break apart with a splash and join across a merging neck.
        for(int j=0;j<256;j++){
            for(int i=0;i<256;i++){
                float a=(i-128)/128f,b=(j-128)/128f;
                float r=(float)sqrt(a*a+b*b);
                float band=b-.24f*a+.16f*(float)sin(4*a+1.7f);
                float key=bell((band+.52f)*6)*bell((a+.11f)*1.55f);
                float silver=line(7*(band+.42f))*255+key*188;
                float horizon=line(28*(band+.24f))*(1.05f-a)*60;
                float rose=line(12*(band-.47f))*max(0,min(1,.65f+a));
                float violet=line(6*(band-.63f));
                float pool=bell((band+.79f)*3);
                float blue=bell((a+.7f-.24f*b)*3);
                float spec=bell(6*(a+.71f-.29f*b))*bell((b-.1f)*1.95f)*210;
                float glint=bell((a-.72f+b*.35f)*9)*bell((b-.08f)*1.9f)*290;
                float edge=220*line(42*(r-.91f));
                float w=.78f*horizon+.71f*silver+.83f*spec+glint+.54f*edge;
                env[j*256+i]=rgb(7+w+70*pool+243*rose+114*violet+27*blue,
                    11+w+140*pool+150*rose+42*violet+155*blue+silver*.08f,
                    27+w*1.04f+215*pool+82*rose+165*violet+213*blue+silver*.33f);
            }
        }
    }
    void splat(float[] field,float a,float b,int radius){
        int l=max(0,(int)a-radius),r=min(G-1,(int)a+radius+1);
        int top=max(0,(int)b-radius),bottom=min(G-1,(int)b+radius+1);
        float inv=1f/(radius*radius);
        for(int j=top;j<=bottom;j++){
            float z=1-sq(b-j)*inv;
            int offset=j*G;
            for(int i=l;i<=r;i++){
                float f=z-sq(i-a)*inv;
                if(f>0)field[offset+i]+=f*f*f;
            }
        }
    }
    float sample(float[] field,int a,float dx,float dy){
        return (1-dy)*(field[a]+dx*(field[a+1]-field[a]))+
            dy*(field[a+G]+dx*(field[a+G+1]-field[a+G]));
    }
    void metal(int size,boolean glass){
        for(int i=0;i<G*G;i++){nearField[i]=0;depth[i]=0;}
        for(int i=0;i<N;i++){
            float a=x[i]*.25f+76,b=y[i]*.25f+76;
            splat(nearField,a,b,10);
            splat(depth,a,b,22);
        }
        float step=150f/size;
        float dxLight=.085f*(float)sin(clock*1.29f),dyLight=.075f*(float)cos(clock*1.65f);
        for(int j=0;j<size;j++){
            float gy=(j+.5f)*step+1;
            int iy=(int)gy;
            float fy=gy-iy;
            for(int i=0;i<size;i++){
                int idx=j*size+i;
                float gx=(i+.5f)*step+1;
                int ix=(int)gx;
                float fx=gx-ix;
                int k=iy*G+ix;
                float density=sample(nearField,k,fx,fy);
                if(density<.396f){pixels[idx]=0;continue;}
                float d2=sq(gx-76)+sq(gy-76);
                if(d2>4796){pixels[idx]=0;continue;}
                float coverage=min(min(1,(density-.396f)*3.9f),(4796-d2)*.013f);
                float fine=1.38f/(.47f+density);
                float a=(sample(nearField,k-1,fx,fy)-sample(nearField,k+1,fx,fy))*fine
                    +(sample(depth,k-1,fx,fy)-sample(depth,k+1,fx,fy))*.257f;
                float b=(sample(nearField,k-G,fx,fy)-sample(nearField,k+G,fx,fy))*fine
                    +(sample(depth,k-G,fx,fy)-sample(depth,k+G,fx,fy))*.257f;
                float rimLight=line((density-.64f)*5);
                float inv=0;
                if(glass){
                    a+=dxLight+.0027f*(gx-76);
                    b+=dyLight+.0027f*(gy-76);
                    inv=127/(float)sqrt(.37f+a*a+b*b);
                    int c=env[(int)(128+b*inv)*256+(int)(128+a*inv)];
                    float edge=rimLight*105;
                    pixels[idx]=rgb(((c>>16&255)+edge)*coverage,((c>>8&255)+edge)*coverage,((c&255)+edge)*coverage);
                }else{
                    float m=1/(float)sqrt(.39f+a*a+b*b)*(a*.51f+b*.86f);
                    float gloss=165*line(8*(m+.62f))+168*rimLight;
                    float base=184*line(1.85f*(m+.07f));
                    pixels[idx]=rgb((base+gloss+14)*coverage,(base*.76f+gloss+87)*coverage,(base*.37f+gloss+178)*coverage);
                }
            }
        }
    }
    // A circular silhouette with an independently moving interior and a stationary
    // softbox. The contact normal launches a narrow wave across the ball.
    void orb(int size,boolean glass){
        float inv=2f/size;
        float ca=(float)cos(turn),sa=(float)sin(turn);
        float sw=(float)sin(phase),cw=(float)cos(phase);
        float lean=.23f*(float)sin(phase*.69f);
        float offset=(float)cos(phase*.81f)*.24f;
        float sweep=1-(1-flare)*2.15f;
        for(int j=0;j<size;j++){
            float b=(j+.5f)*inv-1;
            for(int i=0;i<size;i++){
                float a=(i+.5f)*inv-1;
                int idx=j*size+i;
                float rr=a*a+b*b;
                if(rr>=1){pixels[idx]=0;continue;}
                float z=(float)sqrt(1-rr);
                float s=a*ca+b*sa,t=b*ca-a*sa;
                float curve=t-(s*s-.27f)*(.9f+sw*.51f)-s*cw*.42f-lean;
                float curve2=curve-.34f*(s+sw)*z-offset*z;
                float ray=line(15*curve)*.55f+line(4*curve)*.72f;
                float fold=line(19*curve2)*.47f+line(5*curve2)*.6f;
                float ice=lightBand(a,b,z,offset,lean);
                float glint=line((b+.83f-.09f*a-.79f*a*a)*33)*bell((a+.35f)*2.33f);
                float key=glint*144+bell((b+.80f-.1f*a-.7f*a*a)*7)*bell((a+.4f)*2.8f)*148;
                float edge=151*line(18*(z-.19f))+64*line(9*(z-.39f));
                float fire=flare*line((a*nx+b*ny-sweep)*11);
                float sky=bell((a-.77f+b*.33f)*6.8f)*bell((b+.41f)*3.2f);
                float fiber=line((curve+.16f*z)*62)*.55f+line((curve2-.071f*z)*89)*.7f;
                float hot=fire*187+key+edge+sky*177+fiber*96;
                float w=ray*fold*(94+energy*78);
                float red=0,green=0,blue=0;
                if(glass){
                    float peach=line(5*(b-.72f+.31f*a))*max(0,min(1,.7f+a));
                    red=17+ray*91+fold*28+peach*228+hot+w+ice*19;
                    green=8+ray*40+fold*52+peach*79+hot+w+ice*141;
                    blue=49+ray*137+fold*95+peach*25+hot+w+ice*180;
                }else{
                    float core=152*line(rr*3.4f);
                    red=24+ray*85+fold*39+hot+core+w;
                    green=112+ray*67+fold*37+hot+core+w;
                    blue=237+hot+core;
                }
                int alpha=(int)min(255,(1-rr)*size*62);
                pixels[idx]=(alpha<<24)|(rgb(red,green,blue)&0xffffff);
            }
        }
    }
    float lightBand(float a,float b,float z,float shift,float lean){
        return line((a-.78f+b*b*.42f+shift*z)*6)+line((b-.68f+lean*z)*6)*.43f;
    }
}
