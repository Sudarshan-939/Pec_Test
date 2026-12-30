import test from 'node:test';
import assert from 'node:assert/strict';
import {spawn} from 'node:child_process';
import {join} from 'node:path';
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
 const auth=async id=>(await call('login',{id,password:'Demo@2026!'})).cookie;
 const [s1,s2,s3,m,h,h2,p]=await Promise.all(['STU001','STU002','STU003','MENTOR01','HOD01','HOD02','PRINCIPAL'].map(auth));assert.ok([s1,s2,s3,m,h,h2,p].every(Boolean));
 let qs=await call('practice',{section:'s1',difficulty:'Hard'},s1);assert.equal(qs.status,200);assert.equal(qs.data.length,10);assert.ok(qs.data.every(q=>!('answer'in q)&&q.options.length===4&&q.difficulty==='Hard'));
 for(const level of levels){let r=await call('practice',{section:'s19',difficulty:level,size:200},s1);assert.equal(r.data.length,200);assert.ok(r.data.every(q=>q.difficulty===level));}let q=bank.find(x=>x.id===qs.data[0].id);let pr=await call('practice/answer',{id:q.id,choice:q.answer},s1);assert.equal(pr.data.correct,true);
 assert.equal((await call('exams',{title:'Forbidden',section:'s1',count:3,duration:10},s1)).status,403);
 let created=await call('exams',{title:'Ratio challenge',section:'s3',difficulty:'Medium',count:5,duration:10},m);assert.equal(created.status,200);
 const id=created.data.id;
 assert.equal((await call('dashboard',undefined,s1)).data.exams[0].id,id);
 assert.equal((await call('dashboard',undefined,s2)).data.exams[0].id,id);
 assert.equal((await call('dashboard',undefined,s3)).data.exams.length,0);
 assert.equal((await call('practice',{section:'s1'},s1)).status,409);
 assert.equal((await call('exams/'+id+'/start',{},s3)).status,404);
 let exam=await call('exams/'+id+'/start',{},s1);assert.equal(exam.status,200);assert.equal(exam.data.questions.length,5);assert.ok(exam.data.questions.every(q=>q.section==='s3'&&q.difficulty==='Medium'&&!('answer'in q)));
 for(let i=0;i<exam.data.questions.length;i++){let q=bank.find(x=>x.id===exam.data.questions[i].id);assert.equal((await call('exams/'+id+'/answer',{id:q.id,choice:i===4?(q.answer+1)%4:q.answer},s1)).status,200);}
 let resumed=await call('exams/'+id+'/start',{},s1);assert.equal(Object.keys(resumed.data.answers).length,5);let completed=await call('exams/'+id+'/submit',{},s1);assert.equal(completed.data.score,4);assert.equal(completed.data.total,5);assert.equal((await call('exams/'+id+'/start',{},s1)).data.submitted,true);
 let hod=(await call('dashboard',undefined,h)).data;assert.equal(hod.exams.length,1);assert.equal(hod.exams[0].results[0].score,4);assert.equal(hod.students.length,2);
 assert.equal((await call('dashboard',undefined,h2)).data.exams.length,0);assert.equal((await call('dashboard',undefined,p)).data.students.length,3);
 assert.equal((await call('users',{id:'NEW001',name:'Demo New',role:'student',dept:'ECE',cohort:'III-A',password:'StrongDemo123!'},h)).status,403);
 assert.equal((await call('users',{id:'NEW001',name:'Demo New',role:'student',dept:'ECE',cohort:'III-A',password:'StrongDemo123!'},p)).status,200);
 assert.equal((await call('questions',{section:'s1',prompt:'What is 20% of 100?',options:['10','20','30','40'],answer:1,explanation:'100 × 0.2 = 20'},m)).status,200);
 assert.equal((await fetch(base+'/')).status,200);assert.equal((await fetch(base+'/app.js')).status,200);
 }finally{child.kill();}
});
