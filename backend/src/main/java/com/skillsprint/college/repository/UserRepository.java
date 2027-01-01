package com.skillsprint.college.repository;
import com.skillsprint.college.entity.User;
import com.skillsprint.college.dto.PublicUserDto;
import org.springframework.stereotype.Repository;
import java.sql.*;import java.util.*;
@Repository public class UserRepository {
 private final SqliteStore db;public UserRepository(SqliteStore db){this.db=db;}
 private static final String ACTIVE=" NOT EXISTS (SELECT 1 FROM archived_accounts a WHERE a.user_id=users.id)";
 public User find(String id)throws SQLException{return User.from(db.one("SELECT * FROM users WHERE id=? AND"+ACTIVE,id));}
 public boolean exists(String id)throws SQLException{return db.one("SELECT id FROM users WHERE id=?",id)!=null;}
 public boolean archived(String id)throws SQLException{return db.one("SELECT user_id FROM archived_accounts WHERE user_id=?",id)!=null;}
 public void archive(String id,String actor,long time)throws SQLException{db.run("INSERT INTO archived_accounts(user_id,archived_by,archived_at) VALUES(?,?,?)",id,actor,time);}
 public boolean hasLiveExam(User target,long time)throws SQLException{
  return target.hasRole("student")?db.one("SELECT id FROM exams WHERE dept=? AND (cohort=? OR cohort='ALL') AND finish>?",target.dept(),target.cohort(),time)!=null:db.one("SELECT id FROM exams WHERE owner=? AND finish>?",target.id(),time)!=null;
 }
 public List<User> reportStudents(String dept,long start,String exam)throws SQLException{return db.all("SELECT id,name,dept,cohort,role FROM users WHERE role='student' AND dept=? AND ("+ACTIVE+" OR EXISTS (SELECT 1 FROM archived_accounts a WHERE a.user_id=users.id AND a.archived_at>=?) OR EXISTS (SELECT 1 FROM attempts t WHERE t.user_id=users.id AND t.exam=?))",dept,start,exam).stream().map(User::from).toList();}
 public boolean empty()throws SQLException{return db.one("SELECT id FROM users LIMIT 1")==null;}
 public boolean isDemo()throws SQLException{return db.one("SELECT id FROM users WHERE id='STU001' AND name='Demo Student'")!=null;}
 public void resetPassword(String id,String salt,String hash)throws SQLException{db.run("UPDATE users SET salt=?,hash=? WHERE id=?",salt,hash,id);}
 public void save(User u)throws SQLException{db.run("INSERT INTO users VALUES(?,?,?,?,?,?,?)",u.id(),u.name(),u.role(),u.dept(),u.cohort(),u.salt(),u.hash());}
 public List<PublicUserDto> accountDirectory()throws SQLException{return db.all("SELECT id,name,role,dept,cohort FROM users WHERE role IN ('student','mentor','hod') AND"+ACTIVE+" ORDER BY role,UPPER(dept),UPPER(cohort),id").stream().map(r->new PublicUserDto((String)r.get("id"),(String)r.get("name"),(String)r.get("role"),(String)r.get("dept"),(String)r.get("cohort"))).toList();}
 public List<User> students()throws SQLException{return db.all("SELECT id,name,dept,cohort,role FROM users WHERE role='student' AND"+ACTIVE).stream().map(User::from).toList();}
 public List<User> studentsIn(String dept)throws SQLException{return db.all("SELECT id,name,dept,cohort,role FROM users WHERE role='student' AND dept=? AND"+ACTIVE,dept).stream().map(User::from).toList();}
 public List<Map<String,Object>> registrationOptions()throws SQLException{return db.all("SELECT DISTINCT dept,cohort FROM users WHERE role='student' AND"+ACTIVE+" ORDER BY dept,cohort");}
 public boolean cohortExists(String dept,String cohort)throws SQLException{return db.all("SELECT DISTINCT cohort FROM users WHERE role='student' AND dept=? AND"+ACTIVE,dept).stream().anyMatch(r->Objects.equals(r.get("cohort"),cohort)||cohort.equals("ALL"));}
}