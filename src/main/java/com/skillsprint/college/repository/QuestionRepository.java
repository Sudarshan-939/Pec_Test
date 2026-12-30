package com.skillsprint.college.repository;
import com.skillsprint.college.entity.Question;import com.skillsprint.college.util.JsonCodec;import org.springframework.stereotype.Repository;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Repository public class QuestionRepository {
 private final SqliteStore db;private final JsonCodec json;public QuestionRepository(SqliteStore db,JsonCodec json){this.db=db;this.json=json;}
 public boolean empty()throws Exception{return db.one("SELECT id FROM questions LIMIT 1")==null;}
 public long activeCount()throws Exception{return n(db.one("SELECT COUNT(*) n FROM questions WHERE active=1").get("n"));}
 public void seed(List<Question> bank)throws Exception{List<Object[]> encoded=new ArrayList<>();for(Question q:bank)encoded.add(new Object[]{q.id(),q.section(),json.encode(q.data())});db.batch("INSERT INTO questions(id,section,data,active) VALUES(?,?,?,1)",encoded);}
 public void save(Question q)throws Exception{db.run("INSERT INTO questions(id,section,data,active) VALUES(?,?,?,1)",q.id(),q.section(),json.encode(q.data()));}
 public Question find(Object id)throws Exception{Map<String,Object> r=db.one("SELECT data FROM questions WHERE id=?",id);return r==null?null:new Question(json.map(str(r.get("data"))));}
 public List<Question> practice(String user,Object section,Object difficulty,long size)throws Exception{List<Question> out=new ArrayList<>();for(Map<String,Object> r:db.all("SELECT q.data FROM questions q LEFT JOIN practice p ON p.question=q.id AND p.user_id=? WHERE q.section=? AND q.active=1 AND json_extract(q.data,'$.difficulty')=? ORDER BY (p.question IS NOT NULL), RANDOM() LIMIT ?",user,section,difficulty,size))out.add(new Question(json.map(str(r.get("data")))));return out;}
 public List<String> selectForExam(Object section,Object difficulty,long count)throws Exception{return (same(difficulty,"Mixed")?db.all("SELECT id FROM questions WHERE section=? AND active=1 ORDER BY RANDOM() LIMIT ?",section,count):db.all("SELECT id FROM questions WHERE section=? AND active=1 AND json_extract(data,'$.difficulty')=? ORDER BY RANDOM() LIMIT ?",section,difficulty,count)).stream().map(r->str(r.get("id"))).toList();}
}