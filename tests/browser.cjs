const {chromium}=require('playwright'),assert=require('node:assert/strict'),fs=require('fs')
;(async()=>{
 const browser=await chromium.launch({executablePath:process.env.CHROMIUM||'/usr/bin/chromium',args:['--no-sandbox']})
 const errors=[]
 try{
  const p=await browser.newPage({viewport:{width:1100,height:760}})
  p.on('pageerror',e=>errors.push(e.message))
  await p.setContent(fs.readFileSync('Luma.html','utf8'))
  const r=await p.locator('canvas').boundingBox()
  const move=(x,y,steps=1)=>p.mouse.move(r.x+r.width*x,r.y+r.height*y,{steps})
  for(let mode=0;mode<4;mode++)for(let theme=0;theme<2;theme++){
   await p.locator('nav button').nth(mode).click()
   await p.locator('aside button').nth(theme).click()
   await move(.5,.5);await p.mouse.down()
   await move(.7,.39,6);await move(.76,.69,4)
   await p.mouse.up()
   assert.deepEqual(await p.evaluate(()=>[m,t,menu.open,sim.stirring,pointer]),[mode,theme,false,false,null])
  }
  await p.locator('nav button').nth(3).click()
  await move(.5,.5);await p.mouse.down();await p.waitForTimeout(2170)
  assert.equal(await p.evaluate(()=>menu.open),false)
  await p.mouse.up()
  await move(.5,.09);await p.mouse.down();await p.waitForTimeout(2200)
  assert.equal(await p.evaluate(()=>menu.open),true)
  await p.mouse.up();await p.locator('dialog button').first().click()
  await p.setViewportSize({width:360,height:765})
  assert.ok(await p.evaluate(()=>document.body.scrollWidth<=innerWidth))
  assert.deepEqual(errors,[])
  console.log('All eight theme/mode combinations, menu guards, and mobile layout passed')
 }finally{await browser.close()}
})()
