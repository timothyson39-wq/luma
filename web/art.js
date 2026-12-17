function art(id){
 const c=document.createElement('canvas');c.width=c.height=600
 const g=c.getContext('2d'),tau=Math.PI*2
 g.translate(300,300)
 function grad(a,...s){s.forEach((v,i)=>a.addColorStop(i/(s.length-1),v));return a}
 function light(x,y,r,color){g.fillStyle=grad(g.createRadialGradient(x,y,0,x,y,r),color,color.slice(0,7)+'00');g.fillRect(-300,-300,600,600)}
 const rainbow=grad(g.createLinearGradient(-230,-210,205,220),'#7ceeff','#7989ff','#cf8fff','#ffa6f4','#ffcca2','#63efff','#8a83ff')
 function ring(r,color,w=2,a=0,b=tau){g.beginPath();g.arc(0,0,r,a,b);g.lineWidth=w;g.strokeStyle=color;g.stroke()}
 let glass=id[0]=='c',color=glass?rainbow:'#86cfff'
 if(id.endsWith('rim')){ring(279,color,2);return c}
 if(id.endsWith('dial')){
 for(let i=0;i<36;i++){
 g.rotate(tau/36)
 g.fillStyle=glass?'hsl('+(182+i*4)+',94%,76%)':'#a3dfff'
 g.fillRect(-3,-238,6,i%3?25:51)
 }
 ring(166,color,2);ring(152,color,6,-1.75,-1.39);ring(44,color,3)
 g.fillStyle='#fff';g.beginPath();g.arc(0,-119,11,0,tau);g.fill()
 return c}
 if(id.endsWith('spin')){
   const palette=glass?['#84f9ff','#6ca6ff','#9275ff','#e399ff','#ffb798','#ff77b9']:Array(6).fill('#80caff')
   ring(242,'#213246',1.5);ring(143,'#304258',1.5)
   for(let i=0;i<6;i++){
     let a=palette[i],b=palette[(i+1)%6]
     g.save();g.rotate(i*tau/6-Math.PI/2)
     for(let j=1;j<10;j++){
       let t=-j*tau/60
       ring(238,j==5?'#ffffffad':'#ffffff54',j==5?13:5,t-.004,t+.004)
     }
     g.lineCap='round'
     const arc=grad(g.createLinearGradient(124,-180,210,0),b+'18',a+'77',a,'#ffffff')
     ring(197,arc,46,-.84,-.012)
     ring(197,grad(g.createLinearGradient(124,-180,210,0),'#01051580','#00000b99',a+'00'),40,-.84,-.012)
     ring(175,arc,2,-.84,-.01)
     ring(156,a,3,-.33,0)
     light(197,0,62,a+'b0')
     ring(197,'white',19,-.045,.02)
     ring(239,'white',14,-.01,.01)
     g.restore()
   }
   ring(65,color,2);ring(53,'#182535',1)
   light(0,0,47,glass?'#9461ff88':'#198eff88');ring(10,'white',7)
   return c
 }
}
