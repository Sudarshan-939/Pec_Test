import test from 'node:test';
import assert from 'node:assert/strict';
import {spawn} from 'node:child_process';
import {join} from 'node:path';
import {randomBytes} from 'node:crypto';
import {readFileSync} from 'node:fs';
const {bank,sections,levels}=JSON.parse(readFileSync(new URL('../src/main/resources/question-bank.json',import.meta.url),'utf8'));
test('20 topics, 200 distinct valid MCQs per difficulty',()=>{
 assert.equal(sections.length,20);assert.equal(bank.length,12000);assert.equal(new Set(bank.map(q=>q.prompt)).size,12000);
 for(const s of sections)for(const difficulty of levels)assert.equal(bank.filter(q=>q.section===s.id&&q.difficulty===difficulty).length,200);
 for(const q of bank){assert.equal(new Set(q.options).size,4);assert.ok(q.answer>=0&&q.answer<4);assert.ok(q.explanation);}
});
test('real API: scoped login, practice, exam broadcast, scoring, HOD/principal reports',async()=>{
 const port=18090,child=spawn(process.env.JAVA_EXE||(process.env.JAVA_HOME?join(process.env.JAVA_HOME,'bin',process.platform==='win32'?'java.exe':'java'):'java'),['-jar','target/college-aptitude-1.0.0.jar'],{cwd:new URL('..',import.meta.url),env:{...process.env,SERVER_PORT:String(port),DB_PATH:':memory:',NODE_ENV:'test'},stdio:['ignore','pipe','pipe']});
 try{
 await new Promise((resolve,reject)=>{let t=setTimeout(()=>reject(Error('Server startup timeout')),45000);child.stdout.on('data',d=>{if(String(d).includes('Started CollegeApplication')){clearTimeout(t);resolve();}});child.on('exit',c=>{clearTimeout(t);reject(Error('Server exited '+c));});});
 let base='http://127.0.0.1:'+port;
 async function call(path,body,cookie){const r=await fetch(base+'/api/'+path,{method:body===undefined?'GET':'POST',headers:{...(cookie?{cookie}:{}),...(body===undefined?{}:{'content-type':'application/json'})},body:body===undefined?undefined:JSON.stringify(body)});return {status:r.status,data:await r.json(),cookie:r.headers.get('set-cookie')?.split(';')[0]};}
 assert.equal((await call('dashboard')).status,401);
 assert.equal((await call('login',{id:'STU001',password:'wrong'})).status,401);
 const demoPw=(await call('public-config')).data.demoPassword;assert.ok(demoPw);
 const auth=async id=>(await call('login',{id,password:demoPw})).cookie;
 const [s1,s2,s3,m,h,h2,p]=await Promise.all(['STU001','STU002','STU003','MENTOR01','HOD01','HOD02','PRINCIPAL'].map(auth));assert.ok([s1,s2,s3,m,h,h2,p].every(Boolean));
 const directory=await call('users/directory',undefined,p);assert.equal(directory.status,200);assert.deepEqual(Object.keys(directory.data).sort(),['hods','mentors','students']);assert.equal(directory.data.students.length,3);assert.equal(directory.data.mentors.length,1);assert.equal(directory.data.hods.length,2);
 for(const account of Object.values(directory.data).flat())assert.deepEqual(Object.keys(account).sort(),['cohort','dept','id','name','role']);
 assert.equal((await call('users/directory')).status,401);for(const nonPrincipal of [s1,m,h])assert.equal((await call('users/directory',undefined,nonPrincipal)).status,403);
 let qs=await call('practice',{section:'s1',difficulty:'Hard'},s1);assert.equal(qs.status,200);assert.equal(qs.data.length,10);assert.ok(qs.data.every(q=>!('answer'in q)&&q.options.length===4&&q.difficulty==='Hard'));
 let q=bank.find(x=>x.id===qs.data[0].id);assert.equal((await call('practice/hint',{id:q.id},s1)).status,200);assert.equal((await call('practice/hint',{id:q.id},s2)).status,409);let pr=await call('practice/answer',{id:q.id,choice:q.answer},s1);assert.equal(pr.data.correct,true);assert.equal((await call('practice/hint',{id:q.id},s1)).status,409);
 for(const level of levels){let r=await call('practice',{section:'s19',difficulty:level,size:200},s1);assert.equal(r.data.length,200);assert.ok(r.data.every(q=>q.difficulty===level));}
 assert.equal((await call('exams',{title:'Forbidden',section:'s1',count:3,duration:10},s1)).status,403);
 let created=await call('exams',{title:'Ratio challenge',section:'s3',difficulty:'Medium',count:5,duration:10,cameraEnabled:true},m);assert.equal(created.status,200);
 const id=created.data.id;
 assert.equal((await call('dashboard',undefined,s1)).data.exams[0].id,id);
 assert.equal((await call('dashboard',undefined,s2)).data.exams[0].id,id);
 assert.equal((await call('dashboard',undefined,s3)).data.exams.length,0);
 assert.equal((await call('practice',{section:'s1'},s1)).status,409);
 assert.equal((await call('exams/'+id+'/start',{},s3)).status,404);
 let exam=await call('exams/'+id+'/start',{},s1);assert.equal(exam.status,200);assert.equal(exam.data.questions.length,5);assert.equal(exam.data.cameraEnabled,true);assert.equal((await call('exams/'+id+'/camera',{status:'denied'},s1)).status,200);assert.equal((await call('exams/'+id+'/camera',undefined,m)).data.students[0].status,'Denied');assert.equal((await call('exams/'+id+'/camera',undefined,h)).status,404);assert.equal((await call('practice/hint',{id:q.id},s1)).status,409);assert.ok(exam.data.questions.every(q=>q.section==='s3'&&q.difficulty==='Medium'&&!('answer'in q)));
 for(let i=0;i<exam.data.questions.length;i++){let q=bank.find(x=>x.id===exam.data.questions[i].id);assert.equal((await call('exams/'+id+'/answer',{id:q.id,choice:i===4?(q.answer+1)%4:q.answer},s1)).status,200);}
 let resumed=await call('exams/'+id+'/start',{},s1);assert.equal(Object.keys(resumed.data.answers).length,5);let completed=await call('exams/'+id+'/submit',{},s1);assert.equal(completed.data.score,4);assert.equal(completed.data.total,5);assert.equal(completed.data.answerSheet.length,5);assert.equal(completed.data.answerSheet.filter(q=>q.status==='Right').length,4);assert.equal((await call('exams/'+id+'/camera',{status:'denied'},s1)).status,409);assert.equal((await call('exams/'+id+'/start',{},s1)).data.submitted,true);
 let hod=(await call('dashboard',undefined,h)).data;assert.equal(hod.exams.length,1);assert.equal(hod.exams[0].results[0].score,4);assert.equal(hod.students.length,2);
 assert.equal((await call('dashboard',undefined,h2)).data.exams.length,0);assert.equal((await call('dashboard',undefined,p)).data.students.length,3);
 assert.equal((await call('users',{id:'NEW001',name:'Demo New',role:'student',dept:'ECE',cohort:'III-A',password:randomBytes(16).toString('hex')},h)).status,403);
 const five=()=>randomBytes(4).toString('hex').slice(0,5);
 const newUser={id:'NEW001',name:'Demo New',role:'student',dept:'ECE',cohort:'III-A',password:five()};
 assert.equal((await call('users',{...newUser,password:newUser.password.slice(0,4)},p)).status,400);
 assert.equal((await call('users',newUser,p)).status,200);
 const oldUserCookie=(await call('login',{id:newUser.id,password:newUser.password})).cookie;assert.ok(oldUserCookie);
 const resetPw=five();assert.equal((await call('users/NEW001/reset-password',{password:resetPw.slice(0,4)},p)).status,400);
 assert.equal((await call('users/NEW001/reset-password',{password:resetPw},p)).status,200);assert.equal((await call('me',undefined,oldUserCookie)).status,401);
 assert.ok((await call('login',{id:newUser.id,password:resetPw})).cookie);
 assert.equal((await call('login',{id:newUser.id,password:newUser.password})).status,401);
 assert.equal((await call('questions',{section:'s1',prompt:'What is 20% of 100?',options:['10','20','30','40'],answer:1,explanation:'100 × 0.2 = 20'},m)).status,200);
 const regPw=five();let reg={id:'NEWREG1',name:'Synthetic Registration',dept:'ECE',year:'III',section:'A',password:regPw,confirmPassword:regPw};
 assert.equal((await call('register',{...reg,role:'principal'})).status,400);
 assert.equal((await call('register',{...reg,password:regPw.slice(0,4),confirmPassword:regPw.slice(0,4)})).status,400);
 assert.equal((await call('register',reg)).status,200);
 assert.equal((await call('register',reg)).status,409);
 assert.equal((await call('login',{id:reg.id,password:reg.password})).status,403);
 assert.equal((await call('registrations',undefined,m)).data.length,0);
 assert.equal((await call('registrations/NEWREG1/review',{approve:true},h)).status,404);
 assert.equal((await call('registrations/NEWREG1/review',{approve:true},h2)).status,200);
 assert.ok((await call('login',{id:reg.id,password:reg.password})).cookie);
 for(const role of ['mentor','hod'])assert.equal((await call('users',{id:'DIR_'+role.toUpperCase(),name:'Directory '+role,dept:'ECE',cohort:'II-B',role,password:randomBytes(16).toString('hex')},p)).status,200);
 const refreshedDirectory=(await call('users/directory',undefined,p)).data;
 assert.ok(refreshedDirectory.students.some(a=>a.id===reg.id&&a.dept==='ECE'&&a.cohort==='III-A'));
 assert.ok(refreshedDirectory.mentors.some(a=>a.id==='DIR_MENTOR'&&a.dept==='ECE'&&a.cohort==='II-B'));assert.ok(refreshedDirectory.hods.some(a=>a.id==='DIR_HOD'&&a.dept==='ECE'&&a.cohort==='II-B'));
 const html=await fetch(base+'/');assert.equal(html.status,200);assert.match(await html.text(),/<title>PEC Test/);const script=await fetch(base+'/app.js');assert.equal(script.status,200);assert.match(await script.text(),/PEC Test/);assert.equal((await fetch(base+'/vision/blaze_face_short_range.tflite')).status,200);
 // Principal-target password changes require current acting-principal credentials.
 const selfPw=five(),again=await auth('PRINCIPAL');assert.ok(again);
 assert.equal((await call('users/PRINCIPAL/reset-password',{password:selfPw})).status,401);
 for(const nonPrincipal of [s1,m,h])assert.equal((await call('users/PRINCIPAL/reset-password',{password:selfPw,currentPassword:demoPw},nonPrincipal)).status,403);
 assert.equal((await call('users/UNKNOWN999/reset-password',{password:selfPw},p)).status,404);
 assert.equal((await call('users/PRINCIPAL/reset-password',{password:selfPw.slice(0,4),currentPassword:demoPw},p)).status,400);
 assert.equal((await call('users/PRINCIPAL/reset-password',{password:selfPw},p)).status,400);
 assert.equal((await call('users/PRINCIPAL/reset-password',{password:selfPw,currentPassword:randomBytes(16).toString('hex')},p)).status,403);
 assert.equal((await call('me',undefined,p)).status,200);
 let changed=await call('users/PRINCIPAL/reset-password',{password:selfPw,currentPassword:demoPw},p);assert.equal(changed.status,200);assert.equal(changed.data.signedOut,true);assert.equal(changed.cookie,'session=');
 assert.equal((await call('me',undefined,p)).status,401);assert.equal((await call('me',undefined,again)).status,401);
 assert.equal((await call('login',{id:'PRINCIPAL',password:demoPw})).status,401);
 assert.ok((await call('login',{id:'PRINCIPAL',password:selfPw})).cookie);
 }finally{child.kill();}
});
