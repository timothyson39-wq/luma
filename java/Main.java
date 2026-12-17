package studio.luma.fidget;
import android.app.Activity;
import android.os.*;
import android.graphics.*;
import android.view.*;
import android.content.*;

import static java.lang.Math.*;

public class Main extends Activity {
    Toy toy;

    public void onCreate(Bundle state){
        super.onCreate(state);

        toy=new Toy();
        setContentView(toy);
    }
    public void onResume(){
        super.onResume();
        toy.active=true;
        toy.last=SystemClock.uptimeMillis();
        toy.invalidate();
    }
    public void onPause(){

        toy.active=false;
        toy.cancel();
        super.onPause();
    }
    class Toy extends View {
        SharedPreferences prefs=getPreferences(0);
        int mode=prefs.getInt("mode",0),theme=prefs.getInt("theme",1);
        boolean buzz=prefs.getBoolean("buzz",true);
        String[] names={"Ball","Ratchet","Spinner","Liquid"};
        int[][] ids={{R.drawable.arim,R.drawable.adial,R.drawable.aspin},
                     {R.drawable.crim,R.drawable.cdial,R.drawable.cspin}};
        Bitmap[][] assets=new Bitmap[2][3];
        final Surface sim=new Surface();
        final Bitmap ball=Bitmap.createBitmap(132,132,Bitmap.Config.ARGB_8888);
        final Bitmap water=Bitmap.createBitmap(336,336,Bitmap.Config.ARGB_8888);
        final Bitmap waterLow=Bitmap.createBitmap(232,232,Bitmap.Config.ARGB_8888);
        int slow=0;
        Paint p=new Paint(7);
        RectF box=new RectF();
        Vibrator motor=getSystemService(Vibrator.class);
        float angle,omega=3;
        float ox,oy,px,py,scale,throwX,throwY;
        int samples;
        boolean active,down,drag,holding,menu;
        long last,start,move,beat;
        float step=(float)(PI/18);
        Toy(){
            super(Main.this);
            setBackgroundColor(Color.BLACK);
            for(int i=0;i<2;i++)for(int j=0;j<3;j++)
                assets[i][j]=BitmapFactory.decodeResource(getResources(),ids[i][j]);
            sim.resetWater();sim.studio();
            p.setTextAlign(Paint.Align.CENTER);
            p.setStrokeCap(Paint.Cap.ROUND);
        }
        @Override protected void onSizeChanged(int w,int h,int oldW,int oldH){
            super.onSizeChanged(w,h,oldW,oldH);
            // The entire round canvas accepts circular gestures, including at its edge.
            setSystemGestureExclusionRects(java.util.Collections.singletonList(new Rect(0,0,w,h)));
        }
        float pulse;
        void tick(int power){
            long now=SystemClock.uptimeMillis();
            if(!buzz||now-beat<45||motor==null)return;
            beat=now;
            motor.vibrate(VibrationEffect.createOneShot(power>180?19:10,min(255,power)));
        }
        boolean rotary(){return mode==1||mode==2;}
        void rotate(float delta){
            if(mode==1){
                if(round(angle/step)!=round((angle+delta)/step))tick(135);
            }else{
                // Six markers pass the fixed index at 12 o'clock, in either direction.
                double pitch=PI/3;
                if(floor(angle/pitch)!=floor((angle+delta)/pitch)){
                    pulse=1;
                    tick(135);
                }
            }
            angle+=delta;
        }
        void simulate(float dt){
            pulse=max(0,pulse-dt*17);
            if(!drag){
                if(mode==1)angle+=(round(angle/step)*step-angle)*min(1,dt*25);
                else {rotate(omega*dt);omega*=exp(-.145*dt);if(abs(omega)<.12)omega=0;}
            }
        }
        final Path path=new Path();
        final int[] levels={14,19,24,29,35,42,31,48,90,20,32,60};
        final int[][] colors={{0xff148aff,0xff94eaff,0xffe0ffff,0xff7ae6ff},
                              {0xff6527ee,0xffad78ff,0xfff8c0ff,0xff94e2ff}};
        void drawTrail(Canvas c){
            if(sim.trails<3)return;
            sim.strands();
            float[] x=sim.pathX,y=sim.pathY;
            for(int j=0;j<12;j++){
                int count=sim.ribbon(j);
                p.setColor(colors[theme][j/3]);p.setAlpha(levels[j]);
                path.rewind();path.moveTo(x[0],y[0]);
                for(int i=1;i<count-1;i++)
                    path.quadTo(x[i],y[i],(x[i]+x[i+1])*.5f,(y[i]+y[i+1])*.5f);
                path.lineTo(x[count-1],y[count-1]);path.close();c.drawPath(path,p);
            }
            p.setColor(Color.WHITE);
        }
        void drawImpact(Canvas c,int accent){
            if(sim.rim<=0)return;
            float a=(float)toDegrees(sim.hitAngle),w=9+30*(1-sim.rim);
            p.setStyle(Paint.Style.STROKE);
            for(int j=4;j>=0;j--){
                p.setColor(j==0?Color.WHITE:accent);
                p.setAlpha((int)((j==0?255:46)*sim.rim));
                p.setStrokeWidth(4+8*j);
                c.drawArc(-279,-279,279,279,a-w/2,w,false,p);
            }
            p.setStyle(Paint.Style.FILL);p.setColor(Color.WHITE);
        }
        void shade(Canvas c,float dt,long now,int accent){
            if(mode==0&&drag&&now-move>86)sim.bu=sim.bv=0;
            sim.advance(dt,mode==3,drag);
            if(sim.impact>0)tick((int)sim.impact);
            if(mode==3){
                // Reduce pixel cost after sustained slow frames, never reduce the number of particles.
                long before=System.nanoTime();
                Bitmap layer=slow>=8?waterLow:water;
                int size=layer.getWidth();
                sim.metal(size,theme==1);
                layer.setPixels(sim.pixels,0,size,0,0,size,size);
                box.set(-300,-300,300,300);
                c.drawBitmap(layer,null,box,p);
                if(slow<8)slow=max(0,slow+(System.nanoTime()-before>10500000?1:-1));
            }else{
                drawTrail(c);
                int size=ball.getWidth();
                sim.orb(size,theme==1);
                ball.setPixels(sim.pixels,0,size,0,0,size,size);
                box.set(sim.bx-74,sim.by-74,sim.bx+74,sim.by+74);
                c.drawBitmap(ball,null,box,p);
            }
            drawImpact(c,accent);
        }
        void sprite(Canvas c,int id,float r){
            box.set(-r,-r,r,r);
            c.drawBitmap(assets[theme][id],null,box,p);
        }
        void label(Canvas c,String text,int y,int size,int color){
            p.setColor(color);p.setTextSize(size);c.drawText(text,0,y+size*.33f,p);
        }
        protected void onDraw(Canvas c){
            long now=SystemClock.uptimeMillis();
            float dt=min(48,now-last)*.001f;last=now;
            scale=min(getWidth(),getHeight())/600f;
            c.translate(getWidth()/2f,getHeight()/2f);c.scale(scale,scale);
            p.setColor(Color.WHITE);sprite(c,0,300);
            if(down&&!menu&&!holding&&!drag&&now-start>=2000){
                menu=true;down=false;tick(220);
            }
            int accent=theme==1?0xffd5afff:0xff83dfff;
            if(menu){
                for(int i=0;i<4;i++)label(c,names[i],-184+i*72,38,i==mode?accent:Color.WHITE);
                label(c,theme==1?"C   ·   Glass":"A   ·   Neon",108,35,accent);
                label(c,buzz?"Haptics on":"Haptics off",180,31,Color.LTGRAY);
                return;
            }
            if(rotary()){
                for(int i=0;i<4;i++)simulate(dt/4);
                c.save();c.rotate((float)toDegrees(angle));sprite(c,mode,300);c.restore();
                if(mode==1)c.drawCircle(0,-255,8,p);
                else{
                    p.setColor(accent);p.setAlpha((int)(pulse*110));
                    c.drawCircle(0,-259,19,p);p.setColor(Color.WHITE);
                    c.drawCircle(0,-259,5+pulse*4,p);
                }
            }else shade(c,dt,now,accent);
            if(down&&!drag&&!holding&&now-start>1500){
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(6);
                c.drawArc(-268,-268,268,268,-90,(now-start-1500)*.72f,false,p);
                p.setStyle(Paint.Style.FILL);
            }
            if(active)postInvalidateOnAnimation();
        }
        void cancel(){sim.stirring=false;down=drag=holding=false;}
        public boolean onTouchEvent(MotionEvent e){
            if(scale==0)return true;
            float u=(e.getX()-getWidth()/2f)/scale,v=(e.getY()-getHeight()/2f)/scale;
            long now=e.getEventTime();
            switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                getParent().requestDisallowInterceptTouchEvent(true);
                if(menu){
                    int i=round((v+184)/72);
                    if(abs(u)<168&&i>=0&&i<6){
                        if(i<4){
                            mode=i;sim.trails=0;sim.rim=0;omega=3;menu=false;
                            if(mode==0)sim.grab(25,-49,327,-212);
                            if(mode==3)sim.resetWater();
                        }
                        if(i==4)theme=1-theme;
                        if(i==5)buzz=!buzz;
                        prefs.edit().putInt("mode",mode).putInt("theme",theme).putBoolean("buzz",buzz).apply();
                        tick(120);
                    }else menu=false;
                    invalidate();return true;
                }
                down=true;ox=px=u;oy=py=v;start=move=now;
                samples=0;throwX=throwY=0;
                holding=(mode==3&&sim.wet(u,v))||(mode==0&&hypot(sim.bx-u,sim.by-v)<81);
                if(holding){
                    drag=true;
                    if(mode==3)sim.start(u,v);
                    else sim.bu=sim.bv=0;
                }
                break;
            case MotionEvent.ACTION_MOVE:
                if(!down)break;
                if(!drag&&hypot(u-ox,v-oy)<14)break;
                if(!drag){
                    if(mode==2)omega=0;
                    if(mode==3)sim.start(px,py);
                    if(mode==0)sim.trails=0;
                }
                drag=true;
                float dt=max(5,now-move)*.001f;
                if(rotary()){
                    float da=(float)atan2(px*v-py*u,px*u+py*v);
                    if(hypot(u,v)>42&&hypot(px,py)>42){rotate(da);omega=max(-17,min(17,.32f*omega+.68f*da/dt));}
                }else{
                    float k=samples++==0?1:min(.87f,dt/(dt+.016f));
                    throwX+=k*(max(-2400,min(2400,(u-px)/dt))-throwX);
                    throwY+=k*(max(-2400,min(2400,(v-py)/dt))-throwY);
                    if(mode==3)sim.steer(u,v);
                    else sim.grab(u,v,throwX,throwY);
                }
                px=u;py=v;move=now;break;
            case MotionEvent.ACTION_UP:
                if(down&&drag){
                    boolean still=now-move>86;
                    if(mode==3)sim.lift(still?0:throwX,still?0:throwY);
                    if(mode==0&&still)sim.bu=sim.bv=0;
                    if(rotary()&&still)omega=0;
                }
                cancel();break;
            case MotionEvent.ACTION_CANCEL:cancel();break;
            }
            return true;
        }
    }
}
