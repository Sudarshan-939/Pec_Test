package com.skillsprint.college.service;
import com.skillsprint.college.dto.Requests.Enroll;import com.skillsprint.college.entity.User;import com.skillsprint.college.repository.*;import com.skillsprint.college.config.AppSettings;import com.skillsprint.college.security.*;
import org.springframework.stereotype.Service;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Service public class UserService {
 private final UserRepository users;private final RolePolicy policy;private final PasswordService passwords;private final SqliteStore db;private final SessionRepository sessions;private final AppSettings settings;
 public UserService(UserRepository users,RolePolicy policy,PasswordService passwords,SqliteStore db,SessionRepository sessions,AppSettings settings){this.db=db;this.sessions=sessions;this.settings=settings;this.users=users;this.policy=policy;this.passwords=passwords;}
 public void authorizeEnrollment(User principal){policy.require(principal,"principal");}
 public Map<String,Object> enroll(User principal,Enroll i)throws Exception{
  policy.require(principal,"principal");
  if(!i.id().matches("^[A-Z0-9_-]{3,30}$")||i.name().isBlank()||!List.of("student","mentor","hod").contains(i.role())||i.dept().isBlank()||i.cohort().isBlank()||i.password().length()<10||i.password().length()>100)fail(400,"Valid ID, role, department, group and minimum 10-character password required.");
  if(settings.hosted()&&(i.password().length()<12||i.password().equals("Demo@2026!")))fail(400,"Hosted account passwords must be at least 12 characters and not a demo password.");if(users.find(i.id())!=null)fail(409,"ID already exists");String salt=passwords.randomHex(16);users.save(new User(i.id(),i.name(),i.role(),i.dept(),i.cohort(),salt,passwords.hash(i.password(),salt)));return obj("ok",true);
 }
 public Map<String,Object> reset(User principal,String id,String password)throws Exception{policy.require(principal,"principal");User student=users.find(id);if(student==null||student.hasRole("principal"))fail(404,"Account unavailable");if(password.length()<12||password.length()>100||password.equals("Demo@2026!"))fail(400,"Choose a new password of 12-100 characters (not the local demo password).");return db.transaction(()->{String salt=passwords.randomHex(16);users.resetPassword(id,salt,passwords.hash(password,salt));sessions.revokeUser(id);return obj("ok",true);});}
 public List<User> visibleStudents(User viewer)throws Exception{return users.students().stream().filter(s->policy.viewsStudent(s,viewer)).toList();}
}