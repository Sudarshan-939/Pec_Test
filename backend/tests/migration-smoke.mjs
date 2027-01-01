import assert from 'node:assert/strict';
import {spawn} from 'node:child_process';
import {DatabaseSync} from 'node:sqlite';
import {mkdtempSync,rmSync,rmdirSync,existsSync} from 'node:fs';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {fileURLToPath} from 'node:url';
const localDemoPw=process.env.LOCAL_DEMO_PASSWORD;assert.ok(localDemoPw,'Supply the current local demo password through the test environment only');
const folder=mkdtempSync(join(tmpdir(),'skillsprint-java-migration-')),snapshot=join(folder,'test.sqlite');
const source=new DatabaseSync(process.env.MIGRATION_SOURCE_DB||fileURLToPath(new URL('../data/college.sqlite',import.meta.url)),{readOnly:true});
source.prepare('VACUUM INTO ?').run(snapshot);source.close();
const local=new DatabaseSync(snapshot,{readOnly:true});
const expected=local.prepare('SELECT exam,user_id,score FROM attempts WHERE submitted IS NOT NULL ORDER BY exam,user_id').all();
assert.equal(local.prepare('SELECT COUNT(*) n FROM questions WHERE active=1').get().n,12000);
local.close();
const port=18092, java=process.env.JAVA_EXE||(process.env.JAVA_HOME?join(process.env.JAVA_HOME,'bin',process.platform==='win32'?'java.exe':'java'):'java');
const child=spawn(java,['-jar','target/college-aptitude-1.0.0.jar'],{cwd:new URL('..',import.meta.url),env:{...process.env,SERVER_PORT:String(port),DB_PATH:snapshot,NODE_ENV:'test'},stdio:['ignore','pipe','pipe']});
let logs='';child.stdout.on('data',d=>logs+=String(d));child.stderr.on('data',d=>logs+=String(d));
try{
 await new Promise((resolve,reject)=>{let timer=setTimeout(()=>reject(Error('Server startup timeout')),45000);child.stdout.on('data',()=>{if(logs.includes('Started CollegeApplication')){clearTimeout(timer);resolve();}});child.on('exit',code=>{clearTimeout(timer);reject(Error('Startup exited '+code));});});
 const call=async(path,body,cookie)=>{let r=await fetch('http://127.0.0.1:'+port+'/api/'+path,{method:body===undefined?'GET':'POST',headers:{...(cookie?{cookie}:{}),...(body===undefined?{}:{'Content-Type':'application/json'})},body:body===undefined?undefined:JSON.stringify(body)});return {status:r.status,value:await r.json(),cookie:r.headers.get('set-cookie')?.split(';')[0]};};
 for(const id of ['STU001','STU002','STU003','MENTOR01','HOD01','HOD02','PRINCIPAL']){
  let auth=await call('login',{id,password:localDemoPw});assert.equal(auth.status,200,'Existing login must validate migrated hash');
  let dash=await call('dashboard',undefined,auth.cookie);assert.equal(dash.status,200);assert.equal(dash.value.sections.length,20);
  if(id==='STU001'||id==='STU002'){for(const attempt of expected.filter(x=>x.user_id===id)){let e=dash.value.exams.find(x=>x.id===attempt.exam);assert.equal(e.score,attempt.score);assert.equal(e.status,'Submitted');}}
 }
 let db=new DatabaseSync(snapshot,{readOnly:true});
 assert.deepEqual(db.prepare('SELECT exam,user_id,score FROM attempts WHERE submitted IS NOT NULL ORDER BY exam,user_id').all(),expected);
 assert.equal(db.prepare('SELECT COUNT(*) n FROM questions WHERE active=1').get().n,12000);db.close();
 console.log('Migration test: all seven existing login hashes validate, 20 topics, all prior submitted scores unchanged, 12,000 active questions.');
} catch(e){console.error(logs);throw e;}finally{
 child.kill();await new Promise(r=>child.exitCode!==null?r():child.once('exit',r));
 for(const f of [snapshot,snapshot+'-wal',snapshot+'-shm'])if(existsSync(f))rmSync(f);
 rmdirSync(folder);
}