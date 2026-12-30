package com.skillsprint.college;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.bouncycastle.crypto.generators.SCrypt;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.sql.*;
import java.util.*;
import java.util.regex.*;
import java.util.stream.*;

@SpringBootApplication
@EnableScheduling
public class CollegeApplication {
    public static void main(String[] args) { SpringApplication.run(CollegeApplication.class,args); }
}

@Component
class ResponseHeaders implements Filter {
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException,ServletException {
        HttpServletResponse r=(HttpServletResponse)response;
        r.setHeader("Cache-Control","no-store"); r.setHeader("X-Content-Type-Options","nosniff");
        r.setHeader("Content-Security-Policy","default-src 'self'; style-src 'self'; script-src 'self'; img-src 'self' data:; frame-ancestors 'none'");
        chain.doFilter(request,response);
    }
}

@RestController
class CollegeApi {
    private final ObjectMapper json;
    private final SecureRandom random=new SecureRandom();
    private final Map<String,Rate> attemptsByIp=new HashMap<>();
    private final boolean production="production".equals(System.getenv("NODE_ENV"));
    private Connection db;
    private List<Map<String,Object>> sections;
    private List<String> levels;
    private static final TypeReference<Map<String,Object>> MAP=new TypeReference<>(){};
    private static final TypeReference<List<String>> STRINGS=new TypeReference<>(){};
    private static final Pattern COOKIE=Pattern.compile("(?:^|;\\s*)session=([a-f0-9]+)");
    private static final Pattern EXAM=Pattern.compile("^/api/exams/([a-f0-9-]+)/(start|answer|submit)$");
    private static final long DAY=86400000L;
    private record Rate(int count,long time) {}
    private static class ApiError extends RuntimeException {
        final int status;
        ApiError(int status,String message){super(message);this.status=status;}
    }
    CollegeApi(ObjectMapper json){this.json=json;}
    static Map<String,Object> obj(Object... pairs){
        Map<String,Object> map=new LinkedHashMap<>();
        for(int i=0;i<pairs.length;i+=2)map.put((String)pairs[i],pairs[i+1]);
        return map;
    }
    static String str(Object x){return x==null?"":String.valueOf(x);}
    static String clean(Object x,int len){String s=str(x).trim();return s.substring(0,Math.min(len,s.length()));}
    static String clean(Object x){return clean(x,100);}
    static long n(Object x){return ((Number)x).longValue();}
    static boolean same(Object a,Object b){return Objects.equals(a,b);}
    static boolean integer(Object x){return x instanceof Number a && Double.isFinite(a.doubleValue()) && a.doubleValue()==a.longValue();}
    static Object numeric(Object x){if(x instanceof Number)return x;try{return Double.valueOf(str(x));}catch(Exception e){return null;}}
    static long now(){return System.currentTimeMillis();}
    static void fail(int code,String msg){throw new ApiError(code,msg);}
    static boolean roleIs(Map<String,Object> u,String... roles){return List.of(roles).contains(u.get("role"));}
    static void role(Map<String,Object> u,String... roles){if(!roleIs(u,roles))fail(403,"Access denied");}
    boolean section(Object x){return sections.stream().anyMatch(s->same(s.get("id"),x));}
    static Map<String,Object> publicUser(Map<String,Object> u){return obj("id",u.get("id"),"name",u.get("name"),"role",u.get("role"),"dept",u.get("dept"),"cohort",u.get("cohort"));}
    static Map<String,Object> strip(Map<String,Object> q){Map<String,Object> out=new LinkedHashMap<>(q);out.remove("answer");out.remove("explanation");return out;}
    List<Map<String,Object>> all(String sql,Object... args)throws SQLException{
        try(PreparedStatement p=db.prepareStatement(sql)){
            bind(p,args);try(ResultSet rs=p.executeQuery()){List<Map<String,Object>> result=new ArrayList<>();ResultSetMetaData m=rs.getMetaData();
                while(rs.next()){Map<String,Object> row=new LinkedHashMap<>();for(int i=1;i<=m.getColumnCount();i++)row.put(m.getColumnLabel(i),rs.getObject(i));result.add(row);}return result;
            }
        }
    }
    static void bind(PreparedStatement p,Object... args)throws SQLException {for(int i=0;i<args.length;i++)p.setObject(i+1,args[i]);}
    Map<String,Object> one(String sql,Object... args)throws SQLException {List<Map<String,Object>> rows=all(sql,args);return rows.isEmpty()?null:rows.getFirst();}
    void run(String sql,Object... args)throws SQLException {try(PreparedStatement p=db.prepareStatement(sql)){bind(p,args);p.executeUpdate();}}
    String encode(Object v)throws IOException{return json.writeValueAsString(v);}
    Map<String,Object> parse(String value)throws IOException{return json.readValue(value,MAP);}
    List<String> ids(Map<String,Object> e)throws IOException{return json.readValue(str(e.get("ids")),STRINGS);}
    String randomHex(int size){byte[] b=new byte[size];random.nextBytes(b);return HexFormat.of().formatHex(b);}
    byte[] hash(String password,String salt){return SCrypt.generate(password.getBytes(StandardCharsets.UTF_8),salt.getBytes(StandardCharsets.UTF_8),16384,8,1,64);}
    void createUser(String id,String name,String role,String dept,String cohort,String pw)throws SQLException{
        String salt=randomHex(16);run("INSERT INTO users VALUES(?,?,?,?,?,?,?)",id,name,role,dept,cohort,salt,HexFormat.of().formatHex(hash(pw,salt)));
    }
    @PostConstruct
    @SuppressWarnings("unchecked")
    public synchronized void init()throws Exception {
        String location=System.getenv().getOrDefault("DB_PATH","data/college.sqlite");
        if(!location.equals(":memory:"))Files.createDirectories(Path.of(location).toAbsolutePath().getParent());
        db=DriverManager.getConnection("jdbc:sqlite:"+location);
        try(Statement s=db.createStatement()){
            s.execute("PRAGMA foreign_keys=ON");s.execute("PRAGMA journal_mode=WAL");s.execute("PRAGMA busy_timeout=5000");
            s.execute("CREATE TABLE IF NOT EXISTS users (id TEXT PRIMARY KEY,name TEXT,role TEXT,dept TEXT,cohort TEXT,salt TEXT,hash TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS sessions (token TEXT PRIMARY KEY,user_id TEXT,expires INTEGER)");
            s.execute("CREATE TABLE IF NOT EXISTS questions (id TEXT PRIMARY KEY,section TEXT,data TEXT,active INTEGER NOT NULL DEFAULT 1)");
            s.execute("CREATE TABLE IF NOT EXISTS exams(id TEXT PRIMARY KEY,title TEXT,section TEXT,dept TEXT,cohort TEXT,owner TEXT,start INTEGER,finish INTEGER,ids TEXT)");
            s.execute("CREATE TABLE IF NOT EXISTS attempts(exam TEXT,user_id TEXT,answers TEXT,started INTEGER,submitted INTEGER,score INTEGER,PRIMARY KEY(exam,user_id))");
            s.execute("CREATE TABLE IF NOT EXISTS practice(user_id TEXT,question TEXT,correct INTEGER,PRIMARY KEY(user_id,question))");
            if(all("PRAGMA table_info(questions)").stream().noneMatch(c->same(c.get("name"),"active")))s.execute("ALTER TABLE questions ADD COLUMN active INTEGER NOT NULL DEFAULT 1");
            s.execute("CREATE INDEX IF NOT EXISTS question_section_active ON questions(section,active)");
        }
        Map<String,Object> book;
        try(InputStream in=CollegeApi.class.getResourceAsStream("/question-bank.json")){book=json.readValue(in,MAP);}
        sections=(List<Map<String,Object>>)book.get("sections");levels=(List<String>)book.get("levels");
        List<Map<String,Object>> bank=(List<Map<String,Object>>)book.get("bank");
        // A migrated database is authoritative; never overwrite question variants, retired rows or user-authored material.
        // For a new database only, seed exact canonical 12,000 questions.
        if(one("SELECT id FROM questions LIMIT 1")==null){
            db.setAutoCommit(false);
            try(PreparedStatement p=db.prepareStatement("INSERT INTO questions(id,section,data,active) VALUES(?,?,?,1)")){
                for(Map<String,Object> q:bank){bind(p,q.get("id"),q.get("section"),encode(q));p.addBatch();}p.executeBatch();db.commit();
            }catch(Exception e){db.rollback();throw e;}finally{db.setAutoCommit(true);}
        }
        if(one("SELECT id FROM users LIMIT 1")==null){
            String secret=System.getenv("PRINCIPAL_PASSWORD");
            if(production){if(secret==null||secret.length()<10)throw new IllegalStateException("Set strong PRINCIPAL_PASSWORD when starting production for the first time.");createUser("PRINCIPAL","Principal","principal","ALL","ALL",secret);}
            else {
                String[][] demos={{"STU001","Demo Student","student","CSE-AIML","III-A"},{"STU002","Demo Student 2","student","CSE-AIML","III-A"},{"STU003","Demo ECE Student","student","ECE","III-A"},{"MENTOR01","Demo Mentor","mentor","CSE-AIML","III-A"},{"HOD01","Demo HOD","hod","CSE-AIML","ALL"},{"HOD02","Demo ECE HOD","hod","ECE","ALL"},{"PRINCIPAL","Demo Principal","principal","ALL","ALL"}};
                for(String[] d:demos)createUser(d[0],d[1],d[2],d[3],d[4],"Demo@2026!");
            }
        }
        if(production&&one("SELECT id FROM users WHERE id='STU001' AND name='Demo Student'")!=null)throw new IllegalStateException("Demo database cannot be used in production. Configure a new DB_PATH.");
        System.out.println("SkillSprint Spring Boot database ready: "+one("SELECT COUNT(*) n FROM questions WHERE active=1").get("n")+" active questions");
    }
    @PreDestroy public synchronized void close()throws SQLException {if(db!=null)db.close();}
    Map<String,Object> question(Object id)throws Exception {Map<String,Object> r=one("SELECT data FROM questions WHERE id=?",id);return r==null?null:parse(str(r.get("data")));}
    static boolean matches(Map<String,Object> e,Map<String,Object> u){return roleIs(u,"principal")||(same(u.get("dept"),e.get("dept"))&&(roleIs(u,"hod")||same(e.get("cohort"),"ALL")||same(u.get("cohort"),e.get("cohort"))));}
    List<Map<String,Object>> active(Map<String,Object> u)throws Exception {long t=now();return all("SELECT * FROM exams WHERE start<=? AND finish>? ORDER BY finish",t,t).stream().filter(e->matches(e,u)).toList();}
    Map<String,Object> attempt(Object exam,Object user)throws SQLException{return one("SELECT * FROM attempts WHERE exam=? AND user_id=?",exam,user);}
    Map<String,Object> finish(Map<String,Object> e,Map<String,Object> a)throws Exception {
        if(a.get("submitted")!=null)return a;
        Map<String,Object> answers=parse(str(a.get("answers")));
        int score=0;
        for(String id:ids(e)){Object chosen=answers.get(id);if(integer(chosen)&&n(chosen)==n(question(id).get("answer")))score++;}
        run("UPDATE attempts SET score=?,submitted=? WHERE exam=? AND user_id=? AND submitted IS NULL",score,now(),e.get("id"),a.get("user_id"));
        return attempt(e.get("id"),a.get("user_id"));
    }
    void expire()throws Exception {
        for(Map<String,Object> a:all("SELECT attempts.* FROM attempts JOIN exams ON exams.id=attempts.exam WHERE submitted IS NULL AND finish<=?",now())) {
            finish(one("SELECT * FROM exams WHERE id=?",a.get("exam")),a);
        }
    }
    @Scheduled(fixedDelay=5000) public synchronized void expireBackground(){try{expire();}catch(Exception e){System.err.println("Assessment expiry check failed");}}
    boolean examBlocked(Map<String,Object> u)throws Exception {
        for(Map<String,Object> e:active(u)){Map<String,Object> a=attempt(e.get("id"),u.get("id"));if(a==null||a.get("submitted")==null)return true;}return false;
    }
    String token(HttpServletRequest req){Matcher m=COOKIE.matcher(Objects.toString(req.getHeader("Cookie"),""));return m.find()?m.group(1):null;}
    Map<String,Object> auth(HttpServletRequest req)throws SQLException {String t=token(req);return t==null?null:one("SELECT users.* FROM sessions JOIN users ON sessions.user_id=users.id WHERE token=? AND expires>?",t,now());}
    Map<String,Object> body(HttpServletRequest request)throws Exception{
        byte[] bytes=request.getInputStream().readNBytes(100001);
        if(bytes.length>100000)fail(413,"Request too large");
        try{return bytes.length==0?obj():json.readValue(bytes,MAP);}catch(Exception e){fail(400,"Invalid JSON");return null;}
    }
    Map<String,Object> examSummary(Map<String,Object> e)throws Exception {Map<String,Object> out=new LinkedHashMap<>(e);out.remove("ids");out.put("total",ids(e).size());return out;}
    List<Map<String,Object>> overview(Map<String,Object> u)throws Exception {
        expire();List<Map<String,Object>> result=new ArrayList<>();
        for(Map<String,Object> e:all("SELECT * FROM exams ORDER BY start DESC")) {
            if(!matches(e,u))continue;
            List<Map<String,Object>> students=new ArrayList<>();
            for(Map<String,Object> s:all("SELECT id,name,dept,cohort FROM users WHERE role='student' AND dept=?",e.get("dept"))) {
                if(!same(e.get("cohort"),"ALL")&&!same(e.get("cohort"),s.get("cohort")))continue;
                Map<String,Object> a=attempt(e.get("id"),s.get("id"));Map<String,Object> row=new LinkedHashMap<>(s);
                row.put("status",a!=null&&a.get("submitted")!=null?"Submitted":a!=null?"In progress":now()>n(e.get("finish"))?"Absent":"Not started");
                row.put("score",a==null?null:a.get("score"));students.add(row);
            }
            Map<String,Object> out=examSummary(e);out.put("results",students);result.add(out);
        }return result;
    }
    @RequestMapping("/api/**")
    public synchronized ResponseEntity<Object> request(HttpServletRequest req,HttpServletResponse res) {
        try {
            String origin=req.getHeader("Origin");
            if(req.getMethod().equals("POST")&&origin!=null){
                try{java.net.URI uri=java.net.URI.create(origin);if(!same(uri.getAuthority(),req.getHeader("Host")))fail(403,"Origin not allowed");}catch(IllegalArgumentException e){fail(403,"Origin not allowed");}
            }
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_JSON).body(api(req,res));
        }catch(ApiError e){return ResponseEntity.status(e.status).contentType(MediaType.APPLICATION_JSON).body(obj("error",e.getMessage()));}
        catch(Exception e){System.err.println("API request failed: "+e.getClass().getSimpleName());return ResponseEntity.internalServerError().contentType(MediaType.APPLICATION_JSON).body(obj("error","Server error"));}
    }
    Object api(HttpServletRequest req,HttpServletResponse res)throws Exception {
        String path=req.getRequestURI();boolean post=req.getMethod().equals("POST");
        if(post&&path.equals("/api/login")){
            Map<String,Object> b=body(req);String id=clean(b.get("id")).toUpperCase(Locale.ROOT),key=req.getRemoteAddr()+"|"+id;
            long t=now();Rate r=attemptsByIp.getOrDefault(key,new Rate(0,t));if(t-r.time()>60000)r=new Rate(0,t);
            if(r.count()>=8)fail(429,"Try again in one minute");attemptsByIp.put(key,new Rate(r.count()+1,r.time()));
            Map<String,Object> user=one("SELECT * FROM users WHERE id=?",id);String pw=str(b.get("password"));
            if(user==null||pw.length()>300||!MessageDigest.isEqual(hash(pw,str(user.get("salt"))),HexFormat.of().parseHex(str(user.get("hash")))))fail(401,"Incorrect ID or password");
            attemptsByIp.remove(key);String tok=randomHex(32);run("INSERT INTO sessions VALUES(?,?,?)",tok,user.get("id"),t+DAY);
            res.setHeader("Set-Cookie","session="+tok+"; HttpOnly; SameSite=Strict; Path=/; Max-Age=86400"+(production?"; Secure":""));return publicUser(user);
        }
        Map<String,Object> u=auth(req);if(u==null)fail(401,"Please sign in");
        if(path.equals("/api/logout")&&post){String tok=token(req);if(tok!=null)run("DELETE FROM sessions WHERE token=?",tok);res.setHeader("Set-Cookie","session=; HttpOnly; SameSite=Strict; Path=/; Max-Age=0"+(production?"; Secure":""));return obj("ok",true);}
        if(path.equals("/api/me"))return publicUser(u);
        if(path.equals("/api/dashboard")){
            if(roleIs(u,"student")){
                expire();List<Map<String,Object>> exams=new ArrayList<>();
                for(Map<String,Object> e:all("SELECT * FROM exams ORDER BY start DESC"))if(matches(e,u)){
                    Map<String,Object> a=attempt(e.get("id"),u.get("id")),out=examSummary(e);
                    out.put("status",a!=null&&a.get("submitted")!=null?"Submitted":n(e.get("finish"))<=now()?"Absent":a!=null?"In progress":"Available");
                    out.put("score",a==null?null:a.get("score"));exams.add(out);
                }
                List<Map<String,Object>> progress=all("SELECT q.section,json_extract(q.data,'$.difficulty') difficulty,q.active,COUNT(*) tried,SUM(p.correct) correct FROM practice p JOIN questions q ON q.id=p.question WHERE user_id=? GROUP BY q.section,difficulty,q.active",u.get("id"));
                return obj("user",publicUser(u),"sections",sections,"exams",exams,"progress",progress,"now",now());
            }
            List<Map<String,Object>> students=all("SELECT id,name,dept,cohort FROM users WHERE role=?","student").stream().filter(s->roleIs(u,"principal")||(same(s.get("dept"),u.get("dept"))&&(roleIs(u,"hod")||same(s.get("cohort"),u.get("cohort"))))).toList();
            return obj("user",publicUser(u),"sections",sections,"exams",overview(u),"students",students);
        }
        if(path.equals("/api/practice")&&post){
            role(u,"student");if(examBlocked(u))fail(409,"An exam is live. Finish it before practicing.");
            Map<String,Object> b=body(req);if(!section(b.get("section")))fail(400,"Choose a section");
            Object difficulty=b.get("difficulty")==null?"Easy":b.get("difficulty"),size=numeric(b.get("size")==null?10:b.get("size"));
            if(!levels.contains(difficulty)||!integer(size)||!List.of(10L,20L,50L,100L,200L).contains(n(size)))fail(400,"Choose a valid level and session size");
            List<Map<String,Object>> qs=new ArrayList<>();
            for(Map<String,Object> r:all("SELECT q.data FROM questions q LEFT JOIN practice p ON p.question=q.id AND p.user_id=? WHERE q.section=? AND q.active=1 AND json_extract(q.data,'$.difficulty')=? ORDER BY (p.question IS NOT NULL), RANDOM() LIMIT ?",u.get("id"),b.get("section"),difficulty,n(size)))qs.add(strip(parse(str(r.get("data")))));
            return qs;
        }
        if(path.equals("/api/practice/answer")&&post){
            role(u,"student");if(examBlocked(u))fail(409,"An exam is live.");Map<String,Object> b=body(req),q=question(b.get("id"));Object choice=b.get("choice");
            if(q==null||!integer(choice)||n(choice)<0||n(choice)>3)fail(400,"Invalid answer");boolean correct=n(choice)==n(q.get("answer"));
            run("INSERT INTO practice VALUES(?,?,?) ON CONFLICT(user_id,question) DO UPDATE SET correct=excluded.correct",u.get("id"),q.get("id"),correct?1:0);
            return obj("correct",correct,"answer",q.get("answer"),"explanation",q.get("explanation"));
        }
        if(path.equals("/api/questions")&&post){
            role(u,"mentor","hod");Map<String,Object> b=body(req);String prompt=clean(b.get("prompt"),500),explanation=clean(b.get("explanation"),500);
            List<String> options=b.get("options") instanceof List<?> list?list.stream().map(x->clean(x,150)).toList():List.of();Object answer=b.get("answer");
            if(!section(b.get("section"))||prompt.isBlank()||options.size()!=4||options.stream().anyMatch(String::isBlank)||new HashSet<>(options).size()!=4||!integer(answer)||n(answer)<0||n(answer)>3||explanation.isBlank())fail(400,"Complete all question fields.");
            Map<String,Object> q=obj("id",UUID.randomUUID().toString(),"section",b.get("section"),"prompt",prompt,"options",options,"answer",answer,"explanation",explanation,"difficulty","Custom");
            run("INSERT INTO questions(id,section,data,active) VALUES(?,?,?,1)",q.get("id"),q.get("section"),encode(q));return obj("ok",true);
        }
        if(path.equals("/api/exams")&&post){
            role(u,"mentor","hod");Map<String,Object> b=body(req);String title=clean(b.get("title"));Object section=b.get("section"),count=numeric(b.get("count")),duration=numeric(b.get("duration"));
            String cohort=roleIs(u,"mentor")?str(u.get("cohort")):clean(b.get("cohort"));if(cohort.isBlank())cohort="ALL";final String group=cohort;
            if(title.isBlank()||!section(section)||!integer(count)||n(count)<1||n(count)>100||!integer(duration)||n(duration)<1||n(duration)>180||
                    all("SELECT DISTINCT cohort FROM users WHERE role='student' AND dept=?",u.get("dept")).stream().noneMatch(r->same(r.get("cohort"),group)||same(group,"ALL")))fail(400,"Enter a valid title, section, count, duration and cohort.");
            long start=now(),end=start+n(duration)*60000;if(all("SELECT * FROM exams WHERE finish>? AND dept=?",start,u.get("dept")).stream().anyMatch(e->same(e.get("cohort"),"ALL")||same(group,"ALL")||same(e.get("cohort"),group)))fail(409,"An exam is already live for this group.");
            Object d=b.get("difficulty");final Object difficulty=d==null||str(d).isEmpty()?"Mixed":d;
            if(!same(difficulty,"Mixed")&&!levels.contains(difficulty))fail(400,"Choose a valid difficulty");
            List<String> ids=(same(difficulty,"Mixed")?all("SELECT id FROM questions WHERE section=? AND active=1 ORDER BY RANDOM() LIMIT ?",section,n(count)):all("SELECT id FROM questions WHERE section=? AND active=1 AND json_extract(data,'$.difficulty')=? ORDER BY RANDOM() LIMIT ?",section,difficulty,n(count))).stream().map(r->str(r.get("id"))).toList();
            if(ids.size()!=n(count))fail(400,"Not enough questions for this selection");String id=UUID.randomUUID().toString();
            run("INSERT INTO exams VALUES(?,?,?,?,?,?,?,?,?)",id,title,section,u.get("dept"),cohort,u.get("id"),start,end,encode(ids));return obj("id",id,"start",start,"finish",end);
        }
        Matcher m=EXAM.matcher(path);
        if(post&&m.matches()){
            role(u,"student");Map<String,Object> e=one("SELECT * FROM exams WHERE id=?",m.group(1));
            if(e==null||!matches(e,u))fail(404,"Exam not found");
            Map<String,Object> b=body(req),a=attempt(e.get("id"),u.get("id"));
            if(m.group(2).equals("start")){
                if(a==null&&(now()<n(e.get("start"))||now()>=n(e.get("finish"))))fail(409,"Exam is not open");
                if(a==null){run("INSERT INTO attempts VALUES(?,?,?,?,NULL,NULL)",e.get("id"),u.get("id"),"{}",now());a=attempt(e.get("id"),u.get("id"));}
                if(now()>=n(e.get("finish")))a=finish(e,a);if(a.get("submitted")!=null)return submitted(e,a);
                List<Map<String,Object>> questions=new ArrayList<>();for(String id:ids(e))questions.add(strip(question(id)));
                return obj("id",e.get("id"),"title",e.get("title"),"finish",e.get("finish"),"now",now(),"questions",questions,"answers",parse(str(a.get("answers"))));
            }
            if(a==null)fail(409,"Start the exam first");
            if(a.get("submitted")!=null||now()>=n(e.get("finish"))||m.group(2).equals("submit"))return submitted(e,finish(e,a));
            Object choice=b.get("choice");if(!ids(e).contains(b.get("id"))||!integer(choice)||n(choice)<0||n(choice)>3)fail(400,"Invalid option");
            Map<String,Object> answers=parse(str(a.get("answers")));answers.put(str(b.get("id")),choice);run("UPDATE attempts SET answers=? WHERE exam=? AND user_id=? AND submitted IS NULL",encode(answers),e.get("id"),u.get("id"));return obj("ok",true);
        }
        if(path.equals("/api/users")&&post){
            role(u,"principal");Map<String,Object> b=body(req);String id=clean(b.get("id")).toUpperCase(Locale.ROOT),name=clean(b.get("name")),r=str(b.get("role")),dept=clean(b.get("dept")),cohort=clean(b.get("cohort")),pw=str(b.get("password"));
            if(!id.matches("^[A-Z0-9_-]{3,30}$")||name.isBlank()||!List.of("student","mentor","hod").contains(r)||dept.isBlank()||cohort.isBlank()||pw.length()<10||pw.length()>100)fail(400,"Valid ID, role, department, group and minimum 10-character password required.");
            if(one("SELECT id FROM users WHERE id=?",id)!=null)fail(409,"ID already exists");createUser(id,name,r,dept,cohort,pw);return obj("ok",true);
        }
        fail(404,"Not found");return null;
    }
    Object submitted(Map<String,Object> e,Map<String,Object> a)throws Exception{return obj("submitted",true,"score",a.get("score"),"total",ids(e).size());}
}
