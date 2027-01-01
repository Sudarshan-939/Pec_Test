package com.skillsprint.college.repository;
import com.skillsprint.college.entity.User;
import com.skillsprint.college.dto.PublicUserDto;
import org.springframework.stereotype.Repository;
import java.sql.*;import java.util.*;
@Repository public class UserRepository {
 private final SqliteStore db;public UserRepository(SqliteStore db){this.db=db;}
 public User find(String id)throws SQLException{return User.from(db.one("SELECT * FROM users WHERE id=?",id));}
 public boolean empty()throws SQLException{return db.one("SELECT id FROM users LIMIT 1")==null;}
 public boolean isDemo()throws SQLException{return db.one("SELECT id FROM users WHERE id='STU001' AND name='Demo Student'")!=null;}
 public void resetPassword(String id,String salt,String hash)throws SQLException{db.run("UPDATE users SET salt=?,hash=? WHERE id=?",salt,hash,id);}
 public void save(User u)throws SQLException{db.run("INSERT INTO users VALUES(?,?,?,?,?,?,?)",u.id(),u.name(),u.role(),u.dept(),u.cohort(),u.salt(),u.hash());}
 public List<PublicUserDto> accountDirectory()throws SQLException{return db.all("SELECT id,name,role,dept,cohort FROM users WHERE role IN ('student','mentor','hod') ORDER BY role,UPPER(dept),UPPER(cohort),id").stream().map(r->new PublicUserDto((String)r.get("id"),(String)r.get("name"),(String)r.get("role"),(String)r.get("dept"),(String)r.get("cohort"))).toList();}
 public List<User> students()throws SQLException{return db.all("SELECT id,name,dept,cohort,role FROM users WHERE role='student'").stream().map(User::from).toList();}
 public List<User> studentsIn(String dept)throws SQLException{return db.all("SELECT id,name,dept,cohort,role FROM users WHERE role='student' AND dept=?",dept).stream().map(User::from).toList();}
 public List<Map<String,Object>> registrationOptions()throws SQLException{return db.all("SELECT DISTINCT dept,cohort FROM users WHERE role='student' ORDER BY dept,cohort");}
 public boolean cohortExists(String dept,String cohort)throws SQLException{return db.all("SELECT DISTINCT cohort FROM users WHERE role='student' AND dept=?",dept).stream().anyMatch(r->Objects.equals(r.get("cohort"),cohort)||cohort.equals("ALL"));}
}