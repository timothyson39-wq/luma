package studio.luma.fidget;

import static java.lang.Math.*;

/** Simulation in a 600 unit square. Only touch supplies external momentum.
 *  Fixed timesteps and preallocated storage keep work bounded on the watch.
 */
class Motion {
    final int N=112;
    final float[] x=new float[N], y=new float[N], u=new float[N], v=new float[N];
    final float[] ax=new float[N], ay=new float[N];
    final float h=1f/120;
    float clock=0, debt=0, idle=3;
    float targetX=0,targetY=0, handX=0,handY=0, handU=0,handV=0;
    boolean stirring=false;
    float bx=25,by=-49,bu=327,bv=-212,phase=0,turn=0,spin=1,energy=0;
    float nx=0,ny=1, flare=0, impact=0, hitAngle=0, rim=0;
    float liquidBeat=0,agitation=0;
    final float[] tailX=new float[45],tailY=new float[45];
    int trails=0;
    void resetWater(){
        // A sunflower distribution starts the pool with no preferred axes.
        for(int i=0;i<N;i++){
            float a=i*2.399963f, r=10.1f*(float)sqrt(i+.5f);
            x[i]=r*(float)cos(a); y[i]=r*(float)sin(a);
            u[i]=-y[i]*.32f; v[i]=x[i]*.32f;
        }
        stirring=false;agitation=0;idle=4; debt=0;
    }
    boolean wet(float px,float py){
        for(int i=0;i<N;i++){
            float a=px-x[i], b=py-y[i];
            if(a*a+b*b<920)return true;
        }
        return false;
    }
    void start(float px,float py){
        stirring=true; handX=px;handY=py;targetX=px;targetY=py;
        handU=0;handV=0;idle=0;
        // Displace the pool in a ring around the pad of the finger.
        for(int i=0;i<N;i++){
            float a=x[i]-px,b=y[i]-py;
            float d=(float)sqrt(a*a+b*b+12);
            float kick=465*max(0,1-d/111)/d;
            u[i]+=a*kick;v[i]+=b*kick;
        }
    }
    void steer(float px,float py){
        float k=min(1,261/(float)sqrt(px*px+py*py+1));
        targetX=k*px;targetY=k*py;
    }
    void lift(float vx,float vy){
        if(!stirring)return;
        stirring=false;idle=0;
        float speed=(float)sqrt(vx*vx+vy*vy+1);
        if(speed<260)return;
        agitation=max(agitation,min(1,(speed-260)/700));
        // Carry a flick into the particles near the end of the stroke.
        float gain=min(1,2050/speed);
        for(int i=0;i<N;i++){
            float dx=x[i]-handX,dy=y[i]-handY;
            float k=max(0,1-(dx*dx+dy*dy)/20600)*.77f;
            float side=(dy*vx-dx*vy)/speed;
            float fan=max(-1,min(1,side*.021f))*.39f*min(1,speed/1250);
            u[i]-=fan*vy*gain*k;v[i]+=fan*vx*gain*k;
            u[i]+=(vx*gain-u[i]) * k;
            v[i]+=(vy*gain-v[i]) * k;
        }
    }
    void waterStep(){
        idle=stirring?0:idle+h;
        liquidBeat=max(0,liquidBeat-h);
        float dx=targetX-handX,dy=targetY-handY;
        float gain=min(.48f,24/(float)sqrt(1+dx*dx+dy*dy));
        handU=gain*dx/h;handV=gain*dy/h;
        handX+=handU*h;handY+=handV*h;
        float gather=min(1,max(0,(idle-.54f)*1.55f));
        if(stirring){
            float movement=(float)sqrt(handU*handU+handV*handV);
            agitation+=.19f*(min(1,max(0,(movement-200)/540))-agitation);
        }else if(idle>.42f)agitation=max(0,agitation-h*1.4f);
        float calm=1-agitation;
        float cx=0,cy=0;
        for(int i=0;i<N;i++){
            cx+=x[i];cy+=y[i];ax[i]=0;ay[i]=0;
        }
        cx/=N;cy/=N;
        // Short range pressure, longer range attraction and symmetric viscosity.
        // No persistent links or rest positions between fluid particles.
        for(int i=0;i<N;i++){
            for(int j=0;j<i;j++){
                float rx=x[i]-x[j],ry=y[i]-y[j],q=rx*rx+ry*ry;
                if(q>=2500)continue;
                float r=(float)sqrt(q+.001f);
                float s=1-r*.02f;
                float pressure=2580*max(0,19-r)-(310+695*calm+130*gather)*s*s;
                float viscosity=(3.2f+4*calm+2*gather)*s*s;
                float fx=rx*(pressure/r)+(u[j]-u[i])*viscosity;
                float fy=ry*(pressure/r)+(v[j]-v[i])*viscosity;
                ax[i]+=fx;ax[j]-=fx;ay[i]+=fy;ay[j]-=fy;
            }
        }

        float drag=(float)exp(-h*(.8f+calm*1.16f+gather*1.45f));
        float wave=(float)sin(clock*2.4f),wave2=(float)cos(clock*1.65f);
        float hardest=0,where=0;
        for(int i=0;i<N;i++){
            float rx=x[i]-cx,ry=y[i]-cy;
            float d=(float)sqrt(rx*rx+ry*ry+1);
            // Very weak confinement until the splash has finished spreading.
            float back=.48f+gather*(3.6f+17*max(0,1-86/d));
            ax[i]+=-rx*back-.65f*cx*gather+gather*(1.25f*wave*rx+wave2*ry);
            ay[i]+=-ry*back-.65f*cy*gather+gather*(-1.25f*wave*ry+wave2*rx);
            if(stirring){
                float a=x[i]-handX,b=y[i]-handY;
                float r=(float)sqrt(a*a+b*b+2);
                float near=max(0,1-r/158);
                float press=830*max(0,53-r)/r;
                float follow=near*near*49;
                float pull=14+near*29;
                float lateral=(a*handV-b*handU)*.0009f;
                ax[i]+=a*(press-pull)+(handU-u[i])*follow-b*lateral*near-2*u[i];
                ay[i]+=b*(press-pull)+(handV-v[i])*follow+a*lateral*near-2*v[i];
            }
            u[i]=(u[i]+ax[i]*h)*drag;v[i]=(v[i]+ay[i]*h)*drag;
            float vel2=u[i]*u[i]+v[i]*v[i];
            if(vel2>4840000){
                float limit=2200/(float)sqrt(vel2);u[i]*=limit;v[i]*=limit;
            }
            x[i]+=u[i]*h;y[i]+=v[i]*h;
            float dist=x[i]*x[i]+y[i]*y[i];
            if(dist>69169){
                float inv=1/(float)sqrt(dist);
                float a=x[i]*inv,b=y[i]*inv;
                x[i]=263*a;y[i]=263*b;
                float vn=max(0,u[i]*a+v[i]*b);
                // Retain tangential flow along the curved wall.
                u[i]-=1.42f*vn*a;v[i]-=1.42f*vn*b;
                // Redirect the incident sheet along the tangent. Grazing
                // impacts keep their direction, head-on impacts fan outward.
                float tangent=v[i]*a-u[i]*b;
                float side=rx*(-b)+ry*a;
                float jet=vn*min(.83f,max(-.83f,(tangent+side*7)*.0036f))*agitation;
                float cap=(float)sqrt(tangent*tangent+.72f*vn*vn);
                jet=max(-cap,min(cap,tangent+jet))-tangent;
                u[i]-=b*jet;v[i]+=a*jet;
                if(vn>hardest){hardest=vn;where=(float)atan2(b,a);}
            }
        }
        if(hardest>220&&liquidBeat<=0){
            impact=max(impact,min(165,44+.1f*hardest));
            liquidBeat=.105f;hitAngle=where;rim=.7f;
        }
    }

    void grab(float px,float py,float vx,float vy){
        float k=min(1,205/(float)sqrt(px*px+py*py+.001f));
        bx=px*k;by=py*k;
        float gain=min(1,2000/(float)sqrt(vx*vx+vy*vy+1));
        bu=vx*gain;bv=vy*gain;
    }
    // Two strands follow the recent path. A rolling normal keeps the wake
    // continuous through a bounce or a rapid change of direction.
    final float[] trailA=new float[45],trailB=new float[45],curl=new float[45];
    final float[] pathX=new float[90],pathY=new float[90];
    void strands(){
        for(int i=trails-1;i>=0;i--){
            int front=max(0,i-3),back=min(trails-1,i+3);
            float dx=tailX[front]-tailX[back],dy=tailY[front]-tailY[back];
            float scale=(1-i/44f)/(float)sqrt(dx*dx+dy*dy+48);
            trailA[i]=dy*scale;trailB[i]=-dx*scale;
            curl[i]=(float)sin(phase*2-i*.238f)*min(1,i*.085f)*23;
        }
    }
    int ribbon(int layer){
        int length=min(trails,45-3*(layer%3));
        float size=layer<6?41-5.7f*layer:layer%3==0?6:layer%3==1?3:1.1f;
        float wave=layer<3?0:layer<6?.28f:layer<9?1:-.78f;
        for(int i=0;i<length;i++){
            int k=length*2-1-i;
            float shift=curl[i]*wave;
            float w=size*min(1,(length-1-i)*.14f);
            pathX[i]=tailX[i]+trailA[i]*(shift+w);pathY[i]=tailY[i]+trailB[i]*(shift+w);
            pathX[k]=tailX[i]+trailA[i]*(shift-w);pathY[k]=tailY[i]+trailB[i]*(shift-w);
        }
        return length*2;
    }
    void ballStep(boolean held){
        float speed=(float)sqrt(bu*bu+bv*bv);
        energy+=(min(1,speed/1400)-energy)*.08f;
        spin+=(.43f+bu*.0025f-bv*.0016f-spin)*.047f;
        turn+=spin*h;phase+=h*(1.05f+energy*3);
        flare=max(0,flare-h*2.65f);
        if(!held){
            bu*=.99960008f;bv*=.99960008f;
            bx+=bu*h;by+=bv*h;
            float d=(float)sqrt(bx*bx+by*by);
            if(d>205){
                float a=bx/d,b=by/d,vn=bu*a+bv*b;
                bx=205*a;by=205*b;
                float bounce=vn<75?1:1.965f;
                bu-=a*bounce*vn;bv-=b*bounce*vn;
                if(vn>104){
                    impact=max(impact,min(255,45+.19f*vn));
                    hitAngle=(float)atan2(b,a);rim=1;
                    nx=a;ny=b;flare=1;
                    spin+=(a*bv-b*bu)*.002f;
                }
            }
        }
        for(int i=min(trails,44);i>0;i--){tailX[i]=tailX[i-1];tailY[i]=tailY[i-1];}
        tailX[0]=bx;tailY[0]=by;trails=min(45,trails+1);
    }
    void advance(float dt,boolean liquid,boolean held){
        impact=0;
        debt+=min(.058f,max(0,dt));
        while(debt>=h){
            clock+=h;debt-=h;rim=max(0,rim-4*h);
            if(liquid)waterStep();else ballStep(held);
        }
    }
}
