package com.skillsprint.college.service;
import com.skillsprint.college.dto.Requests.Enroll;import com.skillsprint.college.dto.AccountDirectoryDto;import com.skillsprint.college.entity.User;import com.skillsprint.college.repository.*;import com.skillsprint.college.config.AppSettings;import com.skillsprint.college.security.*;
import org.springframework.stereotype.Service;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Service public class UserService {
 private final UserRepository users;private final RolePolicy policy;private final PasswordService passwords;private final SqliteStore db;private final SessionRepository sessions;private final AppSettings settings;private final RuntimeRepository rates;
 public UserService(UserRepository users,RolePolicy policy,PasswordService passwords,SqliteStore db,SessionRepository sessions,AppSettings settings,RuntimeRepository rates){this.rates=rates;this.db=db;this.sessions=sessions;this.settings=settings;this.users=users;this.policy=policy;this.passwords=passwords;}
 public void authorizeEnrollment(User principal){policy.require(principal,"principal");}
 public AccountDirectoryDto accountDirectory(User principal)throws Exception{
  policy.require(principal,"principal");var accounts=users.accountDirectory();
  return new AccountDirectoryDto(accounts.stream().filter(a->"student".equals(a.role())).toList(),accounts.stream().filter(a->"mentor".equals(a.role())).toList(),accounts.stream().filter(a->"hod".equals(a.role())).toList());
 }
 public Map<String,Object> enroll(User principal,Enroll i)throws Exception{
  policy.require(principal,"principal");
  if(!i.id().matches("^[A-Z0-9_-]{3,30}$")||i.name().isBlank()||!List.of("student","mentor","hod").contains(i.role())||i.dept().isBlank()||i.cohort().isBlank()||i.password().length()<5||i.password().length()>100)fail(400,"Valid ID, role, department, group and minimum 5-character password required.");
  if(settings.hosted()&&PasswordService.isRetiredDemoPassword(i.password()))fail(400,"Choose a password other than the local demo password.");if(users.exists(i.id()))fail(409,"ID already exists");String salt=passwords.randomHex(16);users.save(new User(i.id(),i.name(),i.role(),i.dept(),i.cohort(),salt,passwords.hash(i.password(),salt)));return obj("ok",true);
 }
 public Map<String,Object> reset(User principal,String id,String password,String currentPassword)throws Exception{
  policy.require(principal,"principal");
  User target=users.find(id);if(target==null)fail(404,"Account unavailable");
  if(password.length()<5||password.length()>100||PasswordService.isRetiredDemoPassword(password))fail(400,"Choose a new password of 5-100 characters (not the local demo password).");
  boolean principalTarget=target.hasRole("principal"),self=target.id().equals(principal.id());
  if(principalTarget){
   if(currentPassword.isEmpty())fail(400,"Enter your current principal password to change a principal account.");
   rates.rate("principal-password-reset",principal.id(),5,60000,"Too many password confirmation attempts. Try again in one minute.");
   User acting=users.find(principal.id());
   if(acting==null||!acting.hasRole("principal")||currentPassword.length()>300||!passwords.matches(currentPassword,acting.salt(),acting.hash()))fail(403,"Your current principal password is incorrect.");
  }
  return db.transaction(()->{String salt=passwords.randomHex(16);users.resetPassword(target.id(),salt,passwords.hash(password,salt));sessions.revokeUser(target.id());if(principalTarget)rates.clearRate("principal-password-reset",principal.id());return obj("ok",true,"signedOut",self);});
 }
 public Map<String,Object> archive(User principal,String id,String confirmation,String currentPassword)throws Exception{
  policy.require(principal,"principal");
  User target=users.find(id);
  if(target==null){if(users.archived(id))fail(409,"Account is already deleted.");fail(404,"Account unavailable.");}
  if(!List.of("student","mentor","hod").contains(target.role()))fail(403,"Principal accounts cannot be deleted.");
  if(!id.equals(confirmation))fail(400,"Confirm the exact College ID before deleting.");
  if(currentPassword.isEmpty())fail(400,"Enter your current principal password.");
  rates.rate("principal-account-delete",principal.id(),5,60000,"Too many password confirmation attempts. Try again in one minute.");
  User actor=users.find(principal.id());
  if(actor==null||!actor.hasRole("principal")||currentPassword.length()>300||!passwords.matches(currentPassword,actor.salt(),actor.hash()))fail(403,"Your current principal password is incorrect.");
  if(users.hasLiveExam(target,now()))fail(409,"This account has a live assessment. Wait until it closes before deleting.");
  return db.transaction(()->{users.archive(id,principal.id(),now());sessions.revokeUser(id);rates.clearRate("principal-account-delete",principal.id());return obj("ok",true);});
 }
 public List<User> visibleStudents(User viewer)throws Exception{return users.students().stream().filter(s->policy.viewsStudent(s,viewer)).toList();}
}