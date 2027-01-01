package com.skillsprint.college.repository;
import com.skillsprint.college.entity.User;import org.springframework.stereotype.Repository;import java.sql.*;
@Repository public class SessionRepository {
 private final SqliteStore db;public SessionRepository(SqliteStore db){this.db=db;}
 public User authenticated(String token,long now)throws SQLException{return token==null?null:User.from(db.one("SELECT users.* FROM sessions JOIN users ON sessions.user_id=users.id WHERE token=? AND expires>? AND NOT EXISTS (SELECT 1 FROM archived_accounts a WHERE a.user_id=users.id)",token,now));}
 public void create(String token,String user,long expires)throws SQLException{db.run("INSERT INTO sessions VALUES(?,?,?)",token,user,expires);}
 public void revokeUser(String user)throws SQLException{db.run("DELETE FROM sessions WHERE user_id=?",user);}
 public void revoke(String token)throws SQLException{if(token!=null)db.run("DELETE FROM sessions WHERE token=?",token);}
}