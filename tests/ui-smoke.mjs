const {chromium}=await import(process.env.PLAYWRIGHT_MODULE||'playwright-core');
import assert from 'node:assert/strict';
const browser=await chromium.launch({...(process.env.CHROME_EXE?{executablePath:process.env.CHROME_EXE}:{}),headless:true});
const base=process.env.TEST_URL||'http://127.0.0.1:18091/';
let errors=[];
try{
 const mentor=await browser.newPage({viewport:{width:1280,height:800}}),student=await browser.newPage({viewport:{width:390,height:844}});
 for(const p of [mentor,student])p.on('pageerror',e=>errors.push(e.message));
 const login=async(p,role)=>{await p.goto(base);await p.getByRole('button',{name:role,exact:true}).click();await p.getByRole('button',{name:'Sign in'}).click();await p.waitForSelector('.layout');};
 await login(student,'Student');await student.getByRole('button',{name:'Practice',exact:false}).first().click();await student.waitForSelector('[data-category]');assert.equal(await student.locator('[data-category]').count(),2);await student.locator('[data-category]').nth(1).click();assert.equal(await student.locator('[data-practice]').count(),9);await student.locator('[data-level]').last().click();assert.equal(await student.locator('[data-level]').last().getAttribute('aria-pressed'),'true');
 await student.locator('[data-practice]').first().click();await student.waitForSelector('.option');await student.locator('.option').first().click();assert.equal(await student.locator('.feedback').count(),0);await student.locator('#hint').click();await student.waitForSelector('.hint');await student.locator('#practice-submit').click();await student.waitForSelector('.feedback');await student.getByRole('button',{name:'Exit practice'}).click();
 await login(mentor,'Mentor');await mentor.getByRole('button',{name:'Create exam'}).first().click();await mentor.locator('input[name=title]').fill('UI demonstration test');await mentor.locator('input[name=count]').fill('3');await mentor.locator('input[name=duration]').fill('1');
 // Do not pollute the user's preview database with test exams; actual exam flow was tested against isolated DB. Verify creation UI fields only.
 assert.equal(await mentor.locator('select[name=section] option').count(),20);
 const hodContext=await browser.newContext(),hod=await hodContext.newPage();hod.on('pageerror',e=>errors.push(e.message));await login(hod,'HOD');await hod.getByText('Department overview',{exact:true}).waitFor();
 const principal=await browser.newPage();principal.on('pageerror',e=>errors.push(e.message));await login(principal,'Principal');await principal.getByText('College overview',{exact:true}).waitFor();assert.equal(await principal.locator('tbody tr').count(),3);
 assert.deepEqual(errors,[]);console.log('Browser smoke: mobile practice + feedback, mentor exam form, HOD and Principal scopes; zero JavaScript exceptions.');
}finally{await browser.close();}
