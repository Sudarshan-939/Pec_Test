package com.skillsprint.college.repository;
import com.skillsprint.college.entity.Attempt;import com.skillsprint.college.util.JsonCodec;import org.springframework.stereotype.Repository;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Repository public class AttemptRepository {
 private final SqliteStore db;private final JsonCodec json;public AttemptRepository(SqliteStore db,JsonCodec json){this.db=db;this.json=json;}
 private Attempt map(Map<String,Object> row)throws Exception{return row==null?null:Attempt.from(row,json.map(str(row.get("answers"))));}
 public Attempt find(String exam,String user)throws Exception{return map(db.one("SELECT a.*,p.cancelled,p.warning_count,p.needs_review FROM attempts a LEFT JOIN proctor_state p ON p.exam=a.exam AND p.student=a.user_id WHERE a.exam=? AND a.user_id=?",exam,user));}
 public List<Attempt> expired(long time)throws Exception{List<Attempt> result=new ArrayList<>();for(var r:db.all("SELECT attempts.*,p.cancelled,p.warning_count,p.needs_review FROM attempts JOIN exams ON exams.id=attempts.exam LEFT JOIN proctor_state p ON p.exam=attempts.exam AND p.student=attempts.user_id WHERE submitted IS NULL AND COALESCE(p.cancelled,0)=0 AND finish<=?",time))result.add(map(r));return result;}
 public void start(String exam,String user,long now)throws Exception{db.run("INSERT INTO attempts VALUES(?,?,?,?,NULL,NULL)",exam,user,"{}",now);}
 public void saveAnswers(Attempt a,Map<String,Object> answers)throws Exception{db.run("UPDATE attempts SET answers=? WHERE exam=? AND user_id=? AND submitted IS NULL",json.encode(answers),a.exam(),a.userId());}
 public void finish(Attempt a,int score,long now)throws Exception{db.run("UPDATE attempts SET score=?,submitted=? WHERE exam=? AND user_id=? AND submitted IS NULL",score,now,a.exam(),a.userId());}
}