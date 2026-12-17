const $=s=>document.querySelector(s),el=$('canvas'),ctx=el.getContext('2d'),menu=$('dialog')
const modes=['Bouncing Ball','Ratchet Wheel','Spinner','Liquid Metal']
const tips=['Drag and flick the ball. Watch the light travel across it on impact.','Trace a circle to turn the wheel one notch at a time.','Sweep around the centre and release to let it coast.','Stir slowly, then swipe through the pool and release to send a splash around the rim.']
let m=0,t=1,angle=0,pulse=0,w=3,pointer=null,last=performance.now()
const sprites=['a','c'].map(prefix=>['rim','dial','spin'].map(id=>art(prefix+id)))
const sim=createToy()
function buffer(side){
 const canvas=document.createElement('canvas')
 canvas.height=canvas.width=side
 const g=canvas.getContext('2d'),image=g.createImageData(side,side)
 const rgb=new Uint32Array(image.data.buffer)
 return {side,canvas,draw(){
    let raw=sim.pixels
    for(let i=0;i<rgb.length;i++){
       const pixel=raw[i]
       rgb[i]=(pixel&0xff00ff00)|((pixel&255)<<16)|((pixel>>16)&255)
    }
    g.putImageData(image,0,0)
 }}
}
const ball=buffer(220),pool=buffer(448)
function update(){
 $('h1').textContent=modes[m];$('p').textContent=tips[m]
 document.querySelectorAll('nav button').forEach((b,i)=>b.setAttribute('aria-pressed',i===m))
 document.querySelectorAll('aside button').forEach((b,i)=>b.setAttribute('aria-pressed',i===t))
}
function choose(i){
 pointer=null;sim.stirring=false;m=i;sim.trails=0;sim.rim=0;w=3
 if(m===0)sim.grab(25,-49,327,-212)
 if(m===3)sim.resetWater()
 update();menu.close()
}
modes.forEach((name,i)=>{for(let container of [$('nav'),menu]){
 let b=document.createElement('button');b.textContent=name;b.onclick=()=>choose(i);container.append(b)
}})
document.querySelectorAll('aside button').forEach((b,i)=>b.onclick=()=>{t=i;update()})
for(let name of ['Switch theme','Resume']){let b=document.createElement('button');b.textContent=name;b.onclick=()=>{if(name=='Switch theme')t=1-t;update();menu.close()};menu.append(b)}
update()
const rotary=()=>m===1||m===2
function point(e){const r=el.getBoundingClientRect();return [(e.clientX-r.left)*600/r.width-300,(e.clientY-r.top)*600/r.height-300]}
el.oncontextmenu=e=>e.preventDefault()
el.onpointerdown=e=>{
 if(pointer||e.button!==0)return
 el.setPointerCapture(e.pointerId)
 const [u,v]=point(e)
 let drag=false
 if(m===3&&sim.wet(u,v)){sim.start(u,v);drag=true}
 if(m===0&&Math.hypot(sim.bx-u,sim.by-v)<81){sim.bu=sim.bv=0;drag=true}
 pointer={u,v,drag,vx:0,vy:0,samples:0,time:e.timeStamp,start:performance.now(),id:e.pointerId}
}
el.onpointermove=e=>{
 const p=pointer;if(!p||e.pointerId!==p.id)return
 const [u,v]=point(e),dt=Math.max(.005,(e.timeStamp-p.time)/1000)
 if(!p.drag&&Math.hypot(u-p.u,v-p.v)<14)return
 if(!p.drag){
   if(m===2)w=0
   if(m===3)sim.start(p.u,p.v)
   if(m===0)sim.trails=0
 }
 p.drag=true
 if(rotary()){
    const d=Math.atan2(p.u*v-p.v*u,p.u*u+p.v*v)
    if(Math.hypot(u,v)>42&&Math.hypot(p.u,p.v)>42){turn(d);w=Math.max(-17,Math.min(17,.32*w+.68*d/dt))}
 }else{
    const k=p.samples++?Math.min(.87,dt/(dt+.016)):1
    p.vx+=k*(Math.max(-2400,Math.min(2400,(u-p.u)/dt))-p.vx)
    p.vy+=k*(Math.max(-2400,Math.min(2400,(v-p.v)/dt))-p.vy)
    if(m===3)sim.steer(u,v)
    else sim.grab(u,v,p.vx,p.vy)
 }
 Object.assign(p,{u,v,time:e.timeStamp})
}
el.onlostpointercapture=el.onpointercancel=el.onpointerup=e=>{
 const p=pointer
 if(p?.id!==e.pointerId)return
 if(p.drag){
   const still=e.type!=='pointerup'||e.timeStamp-p.time>86
   if(m===3)sim.lift(still?0:p.vx,still?0:p.vy)
   if(m===0&&still)sim.bu=sim.bv=0
   if(rotary()&&still)w=0
 }
 pointer=null
}
onblur=()=>{pointer=null;sim.stirring=false}
function turn(d){
 const pitch=Math.PI/3
 if(m===2&&Math.floor(angle/pitch)!==Math.floor((angle+d)/pitch))pulse=1
 angle+=d
}
function trail(g){
 if(sim.trails<3)return
 sim.strands()
 const x=sim.pathX,y=sim.pathY
 const colors=t?['#6527ee','#ad78ff','#f8c0ff','#94e2ff']:['#148aff','#94eaff','#e0ffff','#7ae6ff']
 const levels=[14,19,24,29,35,42,31,48,90,20,32,60]
 for(let j=0;j<12;j++){
   const count=sim.ribbon(j)
   g.fillStyle=colors[Math.floor(j/3)]
   g.globalAlpha=levels[j]/255
   g.beginPath();g.moveTo(x[0],y[0])
   for(let i=1;i<count-1;i++)g.quadraticCurveTo(x[i],y[i],(x[i]+x[i+1])*.5,(y[i]+y[i+1])*.5)
   g.lineTo(x[count-1],y[count-1]);g.closePath();g.fill()
 }
 g.globalAlpha=1
}
function edge(g){
 if(sim.rim<=0)return
 const span=.08+.26*(1-sim.rim)
 g.lineCap='round'
 for(let j=4;j>=0;j--){
    g.globalAlpha=sim.rim*(j?.18:1)
    g.strokeStyle=j?(t?'#ae81ff':'#86deff'):'white'
    g.lineWidth=4+8*j;g.beginPath();g.arc(0,0,279,sim.hitAngle-span,sim.hitAngle+span);g.stroke()
 }
 g.globalAlpha=1
}
function render(dt,held){
 const g=ctx,images=sprites[t]
 g.setTransform(1.5,0,0,1.5,450,450);g.fillStyle='black';g.fillRect(-300,-300,600,600)
 g.drawImage(images[0],-300,-300,600,600);g.save()
 if(rotary()){
   pulse=Math.max(0,pulse-17*dt)
   let step=Math.PI/18
   if(!pointer?.drag){
     if(m===1)angle+=(Math.round(angle/step)*step-angle)*Math.min(1,dt*25)
     else{turn(w*dt);w*=Math.exp(-.145*dt);if(Math.abs(w)<.12)w=0}
   }
   g.rotate(angle);g.drawImage(images[m],-300,-300,600,600);g.restore()
   if(m===2){
     g.fillStyle=t?'#d5afff':'#83dfff';g.globalAlpha=.43*pulse;g.beginPath();g.arc(0,-259,19,0,7);g.fill();g.globalAlpha=1
     g.fillStyle='white';g.beginPath();g.arc(0,-259,5+4*pulse,0,7);g.fill()
   }
   if(m===1){g.fillStyle='white';g.beginPath();g.arc(0,-255,8,0,7);g.fill()}
 }else{
   if(m===0&&pointer?.drag&&performance.now()-pointer.time>86)sim.bu=sim.bv=0
   sim.advance(dt,m===3,!!pointer?.drag)
   if(m===3){
     sim.metal(pool.side,t===1);pool.draw();g.drawImage(pool.canvas,-300,-300,600,600)
   }else{
     trail(g);sim.orb(ball.side,t===1);ball.draw()
     g.drawImage(ball.canvas,sim.bx-74,sim.by-74,148,148)
   }
   edge(g);g.restore()
 }
 if(held>1500){g.beginPath();g.arc(0,0,268,-Math.PI/2,-Math.PI/2+Math.PI*(held-1500)/250);g.strokeStyle='white';g.lineWidth=6;g.stroke()}
}
function frame(now){
 requestAnimationFrame(frame)
 let dt=Math.min(.048,Math.max(0,(now-last)/1000));last=now
 if(menu.open)return
 let held=pointer&&!pointer.drag?now-pointer.start:0
 if(held>=2000){pointer=null;menu.showModal();return}
 render(dt,held)
}
requestAnimationFrame(frame)
