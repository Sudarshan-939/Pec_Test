package com.skillsprint.college.repository;
import com.skillsprint.college.entity.Registration;import org.springframework.stereotype.Repository;import java.sql.*;import java.util.*;
@Repository public class RegistrationRepository {
 private final SqliteStore db;public RegistrationRepository(SqliteStore db){this.db=db;}
 public Registration find(String id)throws SQLException{return Registration.from(db.one("SELECT * FROM registration_requests WHERE id=?",id));}
 public List<Registration> all()throws SQLException{return db.all("SELECT * FROM registration_requests ORDER BY requested DESC").stream().map(Registration::from).toList();}
 public void add(Registration r)throws SQLException{db.run("INSERT INTO registration_requests(id,name,dept,cohort,salt,hash,requested,status) VALUES(?,?,?,?,?,?,?,?)",r.id(),r.name(),r.dept(),r.cohort(),r.salt(),r.hash(),r.requested(),r.status());}
 public void review(String id,String status,String reviewer,long time)throws SQLException{db.run("UPDATE registration_requests SET status=?,reviewer=?,reviewed=?,hash='',salt='' WHERE id=? AND status='Pending'",status,reviewer,time,id);}
}