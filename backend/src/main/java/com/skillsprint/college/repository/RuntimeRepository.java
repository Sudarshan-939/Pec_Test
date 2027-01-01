package com.skillsprint.college.repository;
import com.skillsprint.college.util.JsonCodec;import org.springframework.stereotype.Repository;import java.util.*;import java.security.MessageDigest;import java.nio.charset.StandardCharsets;
import static com.skillsprint.college.util.Values.*;
@Repository public class RuntimeRepository{
 public record Run(Set<String> ids,Set<String> submitted,long expires){}
 private final SqliteStore db;private final JsonCodec json;public RuntimeRepository(SqliteStore db,JsonCodec json){this.db=db;this.json=json;}
 public Run run(String id)throws Exception{var r=db.one("SELECT * FROM practice_runs WHERE user_id=?",id);return r==null?null:new Run(new HashSet<>(json.strings(str(r.get("ids")))),new HashSet<>(json.strings(str(r.get("submitted")))),n(r.get("expires")));}
 public void saveRun(String id,Run run)throws Exception{db.run("DELETE FROM practice_runs WHERE expires<?",now());db.run("INSERT INTO practice_runs VALUES(?,?,?,?) ON CONFLICT(user_id) DO UPDATE SET ids=excluded.ids,submitted=excluded.submitted,expires=excluded.expires",id,json.encode(run.ids()),json.encode(run.submitted()),run.expires());}
 private String key(String scope,String value)throws Exception{return java.util.HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest((scope+"|"+value).getBytes(StandardCharsets.UTF_8)));}
 public void rate(String scope,String key,int max,long span,String message)throws Exception{
  long t=now();String hashed=key(scope,key);db.run("DELETE FROM request_rates WHERE started<?",t-600000);
  var r=db.one("SELECT attempts,started FROM request_rates WHERE rate_key=?",hashed);long started=r==null?t:n(r.get("started"));long count=r==null?0:n(r.get("attempts"));if(t-started>span){started=t;count=0;}if(count>=max)fail(429,message);
  db.run("INSERT INTO request_rates VALUES(?,?,?) ON CONFLICT(rate_key) DO UPDATE SET attempts=excluded.attempts,started=excluded.started",hashed,(int)count+1,started);
 }
 public void clearRate(String scope,String value)throws Exception{db.run("DELETE FROM request_rates WHERE rate_key=?",key(scope,value));}
}