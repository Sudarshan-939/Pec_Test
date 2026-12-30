package com.skillsprint.college.service;
import com.skillsprint.college.entity.*;import com.skillsprint.college.repository.*;import com.skillsprint.college.security.*;
import org.springframework.stereotype.Service;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Service public class RegistrationService {
 private final SqliteStore db;private final UserRepository users;private final RegistrationRepository registrations;private final PasswordService passwords;private final RolePolicy policy;
 private record Rate(int count,long start){}
 private final Map<String,Rate> rateByIp=new HashMap<>();
 public RegistrationService(SqliteStore db,UserRepository users,RegistrationRepository registrations,PasswordService passwords,RolePolicy policy){this.db=db;this.users=users;this.registrations=registrations;this.passwords=passwords;this.policy=policy;}
 public Map<String,Object> options()throws Exception{return obj("cohorts",users.registrationOptions());}
 public Map<String,Object> register(Map<String,Object> b,String remote)throws Exception{
  long time=now();rateByIp.entrySet().removeIf(e->time-e.getValue().start()>600000);Rate rate=rateByIp.getOrDefault(remote,new Rate(0,time));if(rate.count()>=8)fail(429,"Too many registration attempts. Try again in 10 minutes.");if(rateByIp.size()>=2000&&!rateByIp.containsKey(remote))fail(429,"Please try again later.");rateByIp.put(remote,new Rate(rate.count()+1,rate.start()));
  String id=clean(b.get("id")).toUpperCase(Locale.ROOT),name=clean(b.get("name")),dept=clean(b.get("dept")).toUpperCase(Locale.ROOT),year=clean(b.get("year")).toUpperCase(Locale.ROOT),section=clean(b.get("section")).toUpperCase(Locale.ROOT),pw=str(b.get("password")),confirm=str(b.get("confirmPassword"));String cohort=year+"-"+section;
  if(b.containsKey("role")&&!same(b.get("role"),"student"))fail(400,"Only student accounts can be requested.");
  if(!id.matches("^[A-Z0-9_-]{3,30}$")||name.length()<2||!dept.matches("^[A-Z0-9][A-Z0-9 _-]{1,29}$")||!List.of("I","II","III","IV").contains(year)||!section.matches("^[A-Z0-9][A-Z0-9-]{0,9}$")||pw.length()<10||pw.length()>100||!pw.equals(confirm))fail(400,"Enter a valid roll number, name, department, year, section, and matching passwords of 10–100 characters.");
  if(!users.cohortExists(dept,cohort))fail(400,"Choose an existing college department and section.");
  if(users.find(id)!=null||registrations.find(id)!=null)fail(409,"This roll number is already registered or has a request. Contact your college staff.");
  String salt=passwords.randomHex(16);registrations.add(new Registration(id,name,dept,cohort,salt,passwords.hash(pw,salt),time,"Pending",null,null));return obj("status","Pending","message","Your student account needs staff approval before sign-in.");
 }
 public List<Map<String,Object>> list(User viewer)throws Exception{
  policy.require(viewer,"mentor","hod","principal");return registrations.all().stream().filter(r->policy.managesRegistration(r.dept(),r.cohort(),viewer)).map(this::safe).toList();
 }
 private Map<String,Object> safe(Registration r){return obj("id",r.id(),"name",r.name(),"dept",r.dept(),"cohort",r.cohort(),"requested",r.requested(),"status",r.status(),"reviewed",r.reviewed());}
 public Map<String,Object> review(User viewer,String id,Object approved)throws Exception{
  policy.require(viewer,"mentor","hod","principal");Registration r=registrations.find(id);if(r==null||!policy.managesRegistration(r.dept(),r.cohort(),viewer))fail(404,"Registration not found");if(!same(r.status(),"Pending"))fail(409,"This request has already been reviewed.");if(!(approved instanceof Boolean))fail(400,"Choose approve or reject.");
  return db.transaction(()->{if(Boolean.TRUE.equals(approved)){if(users.find(r.id())!=null)fail(409,"This roll number is already enrolled.");users.save(new User(r.id(),r.name(),"student",r.dept(),r.cohort(),r.salt(),r.hash()));}String status=Boolean.TRUE.equals(approved)?"Approved":"Rejected";registrations.review(id,status,viewer.id(),now());return obj("status",status);});
 }
}