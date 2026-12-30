package com.skillsprint.college.config;
import com.skillsprint.college.repository.*;import com.skillsprint.college.security.PasswordService;import com.skillsprint.college.entity.User;
import jakarta.annotation.PostConstruct;import org.springframework.stereotype.Component;import java.io.*;import java.nio.charset.StandardCharsets;
@Component public class DatabaseInitializer {
 private final SqliteStore db;private final AppSettings settings;private final QuestionBankConfig bank;private final QuestionRepository questions;private final UserRepository users;private final PasswordService passwords;
 public DatabaseInitializer(SqliteStore db,AppSettings settings,QuestionBankConfig bank,QuestionRepository questions,UserRepository users,PasswordService passwords){this.db=db;this.settings=settings;this.bank=bank;this.questions=questions;this.users=users;this.passwords=passwords;}
 @PostConstruct public void init()throws Exception{synchronized(db.lock()){db.request(()->{
   if(db.postgres()){migrate("/db/migration/hosted/V1__postgres_schema.sql");}else{
   migrate("/db/migration/V1__schema.sql");
   if(db.all("PRAGMA table_info(questions)").stream().noneMatch(c->"active".equals(c.get("name"))))db.exec("ALTER TABLE questions ADD COLUMN active INTEGER NOT NULL DEFAULT 1");
   migrate("/db/migration/V2__question_index.sql");
   if(db.all("PRAGMA table_info(exams)").stream().noneMatch(c->"camera_enabled".equals(c.get("name"))))db.exec("ALTER TABLE exams ADD COLUMN camera_enabled INTEGER NOT NULL DEFAULT 0");
   migrate("/db/migration/V3__student_registration.sql");migrate("/db/migration/V4__proctor_events.sql");migrate("/db/migration/V5__runtime_state.sql");}
   if(questions.empty())questions.seed(bank.bank());
   if(users.empty()){if(settings.production()){String pw=settings.principalPassword();if(pw==null||pw.length()<(settings.hosted()?16:10)||pw.equals("Demo@2026!"))throw new IllegalStateException("Set strong PRINCIPAL_PASSWORD when starting production for the first time.");create("PRINCIPAL","Principal","principal","ALL","ALL",pw);}
    else{String[][] demos={{"STU001","Demo Student","student","CSE-AIML","III-A"},{"STU002","Demo Student 2","student","CSE-AIML","III-A"},{"STU003","Demo ECE Student","student","ECE","III-A"},{"MENTOR01","Demo Mentor","mentor","CSE-AIML","III-A"},{"HOD01","Demo HOD","hod","CSE-AIML","ALL"},{"HOD02","Demo ECE HOD","hod","ECE","ALL"},{"PRINCIPAL","Demo Principal","principal","ALL","ALL"}};for(String[] d:demos)create(d[0],d[1],d[2],d[3],d[4],"Demo@2026!");}}
   if(settings.hosted()){for(var row:db.all("SELECT id,salt,hash FROM users"))if(passwords.matches("Demo@2026!",String.valueOf(row.get("salt")),String.valueOf(row.get("hash"))))throw new IllegalStateException("Hosted database contains insecure demo passwords. Reset through migration first.");}if(settings.production()&&users.isDemo()&&!settings.hosted())throw new IllegalStateException("Demo database cannot be used in production. Configure a new DB_PATH.");
   System.out.println("SkillSprint Spring Boot database ready: "+questions.activeCount()+" active questions");
 return null;});}}
 private void create(String id,String name,String role,String dept,String cohort,String pw)throws Exception{String salt=passwords.randomHex(16);users.save(new User(id,name,role,dept,cohort,salt,passwords.hash(pw,salt)));}
 private void migrate(String resource)throws Exception{try(InputStream in=getClass().getResourceAsStream(resource)){if(in==null)throw new IOException("Missing migration "+resource);String script=new String(in.readAllBytes(),StandardCharsets.UTF_8);for(String sql:script.split(";"))if(!sql.isBlank())db.exec(sql.trim());}}
}