package com.skillsprint.college.repository;
import org.springframework.stereotype.Repository;import java.sql.*;import java.util.*;
@Repository public class PracticeRepository {
 private final SqliteStore db;public PracticeRepository(SqliteStore db){this.db=db;}
 public void record(String user,String question,boolean correct)throws SQLException{db.run("INSERT INTO practice VALUES(?,?,?) ON CONFLICT(user_id,question) DO UPDATE SET correct=excluded.correct",user,question,correct?1:0);}
 public List<Map<String,Object>> progress(String user)throws SQLException{return db.all("SELECT q.section,json_extract(q.data,'$.difficulty') difficulty,q.active,COUNT(*) tried,SUM(p.correct) correct FROM practice p JOIN questions q ON q.id=p.question WHERE user_id=? GROUP BY q.section,difficulty,q.active",user);}
}