package com.skillsprint.college.repository;
import com.skillsprint.college.entity.Exam;import com.skillsprint.college.util.JsonCodec;import org.springframework.stereotype.Repository;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Repository public class ExamRepository {
 private final SqliteStore db;private final JsonCodec json;public ExamRepository(SqliteStore db,JsonCodec json){this.db=db;this.json=json;}
 private Exam map(Map<String,Object> row)throws Exception{return row==null?null:Exam.from(row,json.strings(str(row.get("ids"))));}
 private List<Exam> mapAll(List<Map<String,Object>> rows)throws Exception{List<Exam> result=new ArrayList<>();for(var row:rows)result.add(map(row));return result;}
 public Exam find(String id)throws Exception{return map(db.one("SELECT * FROM exams WHERE id=?",id));}
 public List<Exam> all()throws Exception{return mapAll(db.all("SELECT * FROM exams ORDER BY start DESC"));}
 public List<Exam> active(long now)throws Exception{return mapAll(db.all("SELECT * FROM exams WHERE start<=? AND finish>? ORDER BY finish",now,now));}
 public List<Exam> overlapping(long start,String dept)throws Exception{return mapAll(db.all("SELECT * FROM exams WHERE finish>? AND dept=?",start,dept));}
 public void save(Exam e)throws Exception{db.run("INSERT INTO exams(id,title,section,dept,cohort,owner,start,finish,ids,camera_enabled) VALUES(?,?,?,?,?,?,?,?,?,?)",e.id(),e.title(),e.section(),e.dept(),e.cohort(),e.owner(),e.start(),e.finish(),json.encode(e.ids()),e.cameraEnabled()?1:0);}
}