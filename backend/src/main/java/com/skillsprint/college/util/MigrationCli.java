package com.skillsprint.college.util;
import com.skillsprint.college.repository.SqliteStore;import com.skillsprint.college.security.PasswordService;
import java.sql.*;import java.nio.file.*;import java.io.*;import java.security.MessageDigest;import java.nio.charset.StandardCharsets;import java.util.*;
/** Explicit offline migration. Never sends session tokens, images, local backups or old credential hashes. */
public final class MigrationCli {
 private record Table(String name,List<String> columns,List<String> verification,String order){}
 static Table table(String name,String cols,String verify,String order){return new Table(name,List.of(cols.split(",")),List.of(verify.split(",")),order);}
 private static final List<Table> TABLES=List.of(
 table("users","id,name,role,dept,cohort,salt,hash","id,name,role,dept,cohort","id"),
 table("questions","id,section,data,active","id,section,data,active","id"),
 table("exams","id,title,section,dept,cohort,owner,start,finish,ids,camera_enabled","id,title,section,dept,cohort,owner,start,finish,ids,camera_enabled","id"),
 table("attempts","exam,user_id,answers,started,submitted,score","exam,user_id,answers,started,submitted,score","exam,user_id"),
 table("practice","user_id,question,correct","user_id,question,correct","user_id,question"),
 table("registration_requests","id,name,dept,cohort,salt,hash,requested,status,reviewer,reviewed","id,name,dept,cohort,requested,status,reviewer,reviewed","id"),
 table("proctor_state","exam,student,category,since_at,seen_at,samples,latched,clear_since,warning_count,last_warning,cancelled,needs_review","exam,student,category,since_at,seen_at,samples,latched,clear_since,warning_count,last_warning,cancelled,needs_review","exam,student"),
 table("proctor_events","event_id,exam,student,category,warning_count,observed,reviewer,note","event_id,exam,student,category,warning_count,observed,reviewer,note","event_id"),
 table("archived_accounts","user_id,archived_by,archived_at","user_id,archived_by,archived_at","user_id"));
 public static void run(Map<String,String> env)throws Exception{
  String source=env.get("MIGRATION_SOURCE_SNAPSHOT"),url=env.get("DATABASE_URL"),expectedHost=env.get("MIGRATION_EXPECT_HOST");
  if(source==null||!Files.isRegularFile(Path.of(source)))throw new IllegalStateException("Provide explicit MIGRATION_SOURCE_SNAPSHOT pointing to a validated private SQLite snapshot.");
  boolean apply="YES".equals(env.get("MIGRATION_APPLY"));boolean tls=!"LOCAL_TEST_ONLY".equals(env.get("MIGRATION_TLS_MODE"));
  Map<Table,List<Map<String,Object>>> data=read(Path.of(source));validate(data);
  for(var entry:data.entrySet())System.out.println("Source "+entry.getKey().name()+" "+entry.getValue().size()+" rows");
  System.out.println("Relationships verified; sessions, runtime state, credentials, camera frames, logs and backups are not copied.");
  if(url==null||url.isBlank()){if(apply)throw new IllegalStateException("DATABASE_URL required to apply.");System.out.println("Dry run: local snapshot only, target not configured.");return;}
  var pg=SqliteStore.postgresSettings(url,tls);if(expectedHost==null||!expectedHost.equals(pg.host()))throw new IllegalStateException("Target host does not match MIGRATION_EXPECT_HOST.");
  try(SqliteStore target=new SqliteStore(pg)){target.request(()->{
   for(Table t:TABLES){var exists=target.one("SELECT to_regclass(?) AS name",t.name());if(exists.get("name")!=null&&number(target.one("SELECT COUNT(*) AS n FROM "+t.name()).get("n"))!=0)throw new IllegalStateException("Target is not empty; refusing to overwrite.");}
   var sessions=target.one("SELECT to_regclass('sessions') AS name");if(sessions.get("name")!=null&&number(target.one("SELECT COUNT(*) AS n FROM sessions").get("n"))!=0)throw new IllegalStateException("Target has active session records; refusing to overwrite.");
   if(!apply){System.out.println("Dry run: correct empty target verified; no changes.");return null;}
   String principal=env.get("PRINCIPAL_PASSWORD");if(principal==null||principal.length()<16||principal.length()>100||PasswordService.isRetiredDemoPassword(principal))throw new IllegalStateException("Set a new strong principal password (16-100 chars).");
   try(InputStream in=MigrationCli.class.getResourceAsStream("/db/migration/hosted/V1__postgres_schema.sql")){String schema=new String(Objects.requireNonNull(in).readAllBytes(),StandardCharsets.UTF_8);for(String statement:schema.split(";"))if(!statement.isBlank())target.exec(statement);}
   try(InputStream in=MigrationCli.class.getResourceAsStream("/db/migration/V6__archived_accounts.sql")){target.exec(new String(Objects.requireNonNull(in).readAllBytes(),StandardCharsets.UTF_8));}
   PasswordService p=new PasswordService();for(var entry:data.entrySet()){Table t=entry.getKey();List<Object[]> batch=new ArrayList<>();for(var old:entry.getValue()){var row=new LinkedHashMap<>(old);if(t.name().equals("users")){String salt=p.randomHex(16);row.put("salt",salt);row.put("hash",p.hash("principal".equals(row.get("role"))?principal:p.randomHex(32),salt));}if(t.name().equals("registration_requests")&&"Pending".equals(row.get("status"))){String salt=p.randomHex(16);row.put("salt",salt);row.put("hash",p.hash(p.randomHex(32),salt));}else if(t.name().equals("registration_requests")){row.put("salt","");row.put("hash","");}batch.add(t.columns().stream().map(row::get).toArray());}
    if(!batch.isEmpty())target.batch("INSERT INTO "+t.name()+"("+String.join(",",t.columns())+") VALUES("+String.join(",",Collections.nCopies(t.columns().size(),"?"))+")",batch);
    List<Map<String,Object>> check=target.all("SELECT "+String.join(",",t.verification())+" FROM "+t.name()+" ORDER BY "+t.order());
    if(check.size()!=entry.getValue().size()||!digest(entry.getValue(),t.verification()).equals(digest(check,t.verification())))throw new IllegalStateException("Target verification failed for "+t.name());System.out.println("Verified target "+t.name()+" "+check.size()+" rows");
   }
   if(!data.get(TABLES.get(7)).isEmpty())target.exec("SELECT setval(pg_get_serial_sequence('proctor_events','event_id'),(SELECT max(event_id) FROM proctor_events),true)");
   if(number(target.one("SELECT COUNT(*) AS n FROM sessions").get("n"))!=0)throw new IllegalStateException("Unexpected active sessions.");
   System.out.println("Migration ready to commit. All approved durable row hashes match (credential columns deliberately re-keyed).");return null;
  });if(apply)System.out.println("Migration committed. Principal uses the new secure password; imported nonprincipal accounts require principal reset.");}
 }
 private static Map<Table,List<Map<String,Object>>> read(Path source)throws Exception{
  Map<Table,List<Map<String,Object>>> out=new LinkedHashMap<>();try(Connection c=DriverManager.getConnection("jdbc:sqlite:file:"+source.toAbsolutePath().toString().replace('\\','/')+"?mode=ro")){try(Statement s=c.createStatement();ResultSet r=s.executeQuery("PRAGMA integrity_check")){if(!r.next()||!"ok".equals(r.getString(1)))throw new IllegalStateException("Source integrity check failed.");}
   for(Table t:TABLES){boolean exists;try(PreparedStatement s=c.prepareStatement("SELECT 1 FROM sqlite_master WHERE type='table' AND name=?")){s.setString(1,t.name());try(ResultSet r=s.executeQuery()){exists=r.next();}}
    if(!exists){if(Set.of("registration_requests","proctor_state","proctor_events","archived_accounts").contains(t.name())){out.put(t,List.of());continue;}throw new IllegalStateException("Source table missing: "+t.name());}
    List<Map<String,Object>> rows=new ArrayList<>();try(Statement s=c.createStatement();ResultSet r=s.executeQuery("SELECT "+String.join(",",t.columns())+" FROM "+t.name()+" ORDER BY "+t.order())){while(r.next()){var row=new LinkedHashMap<String,Object>();for(String col:t.columns())row.put(col,r.getObject(col));rows.add(row);}}out.put(t,rows);
   }
  }return out;
 }
 private static long number(Object o){return ((Number)o).longValue();}
 private static Set<String> names(List<Map<String,Object>> rows,String key){Set<String> out=new HashSet<>();for(var r:rows)out.add(String.valueOf(r.get(key)));return out;}
 private static void validate(Map<Table,List<Map<String,Object>>> d)throws Exception{
  var u=names(d.get(TABLES.get(0)),"id");var q=names(d.get(TABLES.get(1)),"id");var e=names(d.get(TABLES.get(2)),"id");var json=new com.fasterxml.jackson.databind.ObjectMapper();Map<String,Set<String>> examQuestions=new HashMap<>();Map<String,Long> end=new HashMap<>();
  if(d.get(TABLES.get(0)).stream().filter(r->"principal".equals(r.get("role"))).count()!=1)throw new IllegalStateException("One principal required.");
  for(var row:d.get(TABLES.get(2))){if(!u.contains(row.get("owner")))throw new IllegalStateException("Exam owner missing.");Set<String> ids=new HashSet<>();for(var id:json.readTree(String.valueOf(row.get("ids")))){if(!q.contains(id.asText()))throw new IllegalStateException("Exam question missing.");ids.add(id.asText());}examQuestions.put((String)row.get("id"),ids);end.put((String)row.get("id"),number(row.get("finish")));}
  Set<String> cancelled=new HashSet<>();for(var r:d.get(TABLES.get(6)))if(number(r.get("cancelled"))==1)cancelled.add(r.get("exam")+"|"+r.get("student"));
  for(var row:d.get(TABLES.get(3))){String exam=(String)row.get("exam");if(!e.contains(exam)||!u.contains(row.get("user_id")))throw new IllegalStateException("Attempt references missing.");if(row.get("submitted")==null&&end.get(exam)>System.currentTimeMillis()&&!cancelled.contains(exam+"|"+row.get("user_id")))throw new IllegalStateException("Active attempt exists; wait until completed before migration.");var keys=json.readTree(String.valueOf(row.get("answers"))).fieldNames();while(keys.hasNext())if(!examQuestions.get(exam).contains(keys.next()))throw new IllegalStateException("Attempt answer references missing question.");}
  for(var row:d.get(TABLES.get(4)))if(!u.contains(row.get("user_id"))||!q.contains(row.get("question")))throw new IllegalStateException("Practice reference missing.");
  for(var row:d.get(TABLES.get(8)))if(!u.contains(row.get("user_id"))||!u.contains(row.get("archived_by"))||d.get(TABLES.get(0)).stream().anyMatch(r->Objects.equals(r.get("id"),row.get("user_id"))&&"principal".equals(r.get("role"))))throw new IllegalStateException("Invalid archived account reference.");
  for(int i=6;i<8;i++)for(var row:d.get(TABLES.get(i)))if(!u.contains(row.get("student"))||!e.contains(row.get("exam")))throw new IllegalStateException("Observation reference missing.");
 }
 private static String digest(List<Map<String,Object>> rows,List<String> columns)throws Exception{MessageDigest hash=MessageDigest.getInstance("SHA-256");for(var row:rows)for(String col:columns){Object v=row.get(col);String s=v==null?"NULL":"VALUE:"+v;byte[] bytes=s.getBytes(StandardCharsets.UTF_8);hash.update(java.nio.ByteBuffer.allocate(4).putInt(bytes.length).array());hash.update(bytes);}return HexFormat.of().formatHex(hash.digest());}
 private MigrationCli(){}
}