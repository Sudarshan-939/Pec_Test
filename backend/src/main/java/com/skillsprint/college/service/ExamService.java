package com.skillsprint.college.service;
import com.skillsprint.college.config.QuestionBankConfig;import com.skillsprint.college.dto.Requests.*;import com.skillsprint.college.entity.*;
import com.skillsprint.college.mapper.ApiMapper;import com.skillsprint.college.repository.*;import com.skillsprint.college.security.RolePolicy;
import org.springframework.stereotype.Service;import org.springframework.scheduling.annotation.Scheduled;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Service public class ExamService {
 private final SqliteStore db;private final ExamRepository exams;private final AttemptRepository attempts;private final QuestionRepository questions;private final UserRepository users;private final QuestionBankConfig bank;private final RolePolicy policy;private final ProctorService proctor;
 public ExamService(SqliteStore db,ExamRepository exams,AttemptRepository attempts,QuestionRepository questions,UserRepository users,QuestionBankConfig bank,RolePolicy policy,ProctorService proctor){this.db=db;this.exams=exams;this.attempts=attempts;this.questions=questions;this.users=users;this.bank=bank;this.policy=policy;this.proctor=proctor;}
 public boolean blocksPractice(User user)throws Exception{for(Exam e:exams.active(now()))if(policy.matches(e,user)){Attempt a=attempts.find(e.id(),user.id());if(a==null||!a.completed()&&!a.cancelled())return true;}return false;}
 public Attempt finish(Exam e,Attempt a)throws Exception{if(a.completed()||a.cancelled())return a;int score=0;for(String id:e.ids()){Object choice=a.answers().get(id);if(integer(choice)&&n(choice)==questions.find(id).answer())score++;}attempts.finish(a,score,now());proctor.clearAttempt(e.id(),a.userId());return attempts.find(e.id(),a.userId());}
 public void expire()throws Exception{for(Attempt a:attempts.expired(now()))finish(exams.find(a.exam()),a);}
 @Scheduled(fixedDelay=5000) public void expireBackground(){if(db.postgres())return;synchronized(db.lock()){try{expire();}catch(Exception e){System.err.println("Assessment expiry check failed");}}}
 public void authorizeCreate(User u){policy.require(u,"mentor","hod");}
 public void authorizeAttempt(User u,String id)throws Exception{scoped(u,id);}
 public Map<String,Object> create(User u,CreateExam b)throws Exception{
  policy.require(u,"mentor","hod");String cohort=u.hasRole("mentor")?u.cohort():b.cohort();if(cohort.isBlank())cohort="ALL";final String group=cohort;
  if(b.title().isBlank()||!bank.containsSection(b.section())||!integer(b.count())||n(b.count())<1||n(b.count())>100||!integer(b.duration())||n(b.duration())<1||n(b.duration())>180||!users.cohortExists(u.dept(),group))fail(400,"Enter a valid title, section, count, duration and cohort.");
  long start=now(),end=start+n(b.duration())*60000;if(exams.overlapping(start,u.dept()).stream().anyMatch(e->same(e.cohort(),"ALL")||same(group,"ALL")||same(e.cohort(),group)))fail(409,"An exam is already live for this group.");
  if(!same(b.difficulty(),"Mixed")&&!bank.levels().contains(b.difficulty()))fail(400,"Choose a valid difficulty");
  List<String> ids=questions.selectForExam(b.section(),b.difficulty(),n(b.count()));if(ids.size()!=n(b.count()))fail(400,"Not enough questions for this selection");
  String id=UUID.randomUUID().toString();exams.save(new Exam(id,b.title(),str(b.section()),u.dept(),group,u.id(),start,end,ids,b.cameraEnabled()));return obj("id",id,"start",start,"finish",end);
 }
 private Exam scoped(User u,String id)throws Exception{policy.require(u,"student");Exam e=exams.find(id);if(e==null||!policy.matches(e,u))fail(404,"Exam not found");return e;}
 public Map<String,Object> start(User u,String id)throws Exception{
  Exam e=scoped(u,id);Attempt a=attempts.find(e.id(),u.id());if(a==null&&(now()<e.start()||now()>=e.finish()))fail(409,"Exam is not open");
  if(a==null){attempts.start(e.id(),u.id(),now());a=attempts.find(e.id(),u.id());}
  if(a.cancelled())return cancelled(e,a);if(now()>=e.finish())a=finish(e,a);if(a.completed())return review(e,a);
  List<Map<String,Object>> qs=new ArrayList<>();for(String qid:e.ids())qs.add(ApiMapper.strip(questions.find(qid)));
  return obj("id",e.id(),"title",e.title(),"finish",e.finish(),"now",now(),"questions",qs,"answers",a.answers(),"cameraEnabled",e.cameraEnabled(),"cameraRelay",!db.postgres(),"reviewOnly",db.postgres(),"warningCount",a.warnings(),"needsReview",a.needsReview());
 }
 public Map<String,Object> answer(User u,String id,Answer b)throws Exception{return update(u,id,b,false);}
 public Map<String,Object> submit(User u,String id)throws Exception{return update(u,id,null,true);}
 private Map<String,Object> update(User u,String id,Answer b,boolean submit)throws Exception{
  Exam e=scoped(u,id);Attempt a=attempts.find(e.id(),u.id());if(a==null)fail(409,"Start the exam first");
  if(a.cancelled())return cancelled(e,a);if(a.completed()||now()>=e.finish()||submit)return review(e,finish(e,a));
  if(b.id()==null||!e.ids().contains(b.id())||!integer(b.choice())||n(b.choice())<0||n(b.choice())>3)fail(400,"Invalid option");
  Map<String,Object> answers=new LinkedHashMap<>(a.answers());answers.put(str(b.id()),b.choice());attempts.saveAnswers(a,answers);return obj("ok",true);
 }
 private Map<String,Object> cancelled(Exam e,Attempt a){return obj("cancelled",true,"warningCount",a.warnings(),"message","Exam stopped; saved answers are preserved for mentor review.");}
 private Map<String,Object> review(Exam e,Attempt a)throws Exception{
  List<Map<String,Object>> sheet=new ArrayList<>();for(String id:e.ids()){Question q=questions.find(id);Object chosen=a.answers().get(id);sheet.add(obj("id",id,"prompt",q.data().get("prompt"),"options",q.data().get("options"),"chosen",chosen,"correct",q.answer(),"status",chosen==null?"Unanswered":integer(chosen)&&n(chosen)==q.answer()?"Right":"Wrong","explanation",q.explanation()));}return obj("submitted",true,"score",a.score(),"total",e.ids().size(),"answerSheet",sheet);
 }
 public List<Map<String,Object>> studentDashboard(User u)throws Exception{
  expire();List<Map<String,Object>> out=new ArrayList<>();for(Exam e:exams.all())if(policy.matches(e,u)){
   Attempt a=attempts.find(e.id(),u.id());Map<String,Object> x=ApiMapper.exam(e);x.put("status",a!=null&&a.cancelled()?"Cancelled":a!=null&&a.completed()?"Submitted":e.finish()<=now()?"Absent":a!=null?"In progress":"Available");x.put("score",a==null||!a.completed()?null:a.score());x.put("warningCount",a==null?0:a.warnings());x.put("needsReview",a!=null&&a.needsReview());out.add(x);}
  return out;
 }
 public List<Map<String,Object>> staffDashboard(User u)throws Exception{
  expire();List<Map<String,Object>> out=new ArrayList<>();for(Exam e:exams.all())if(policy.matches(e,u)){
   List<Map<String,Object>> students=new ArrayList<>();for(User s:users.reportStudents(e.dept(),e.start(),e.id())){
    if(!same(e.cohort(),"ALL")&&!same(e.cohort(),s.cohort()))continue;
    Attempt a=attempts.find(e.id(),s.id());Map<String,Object> row=ApiMapper.student(s);row.put("status",a!=null&&a.cancelled()?"Cancelled":a!=null&&a.completed()?"Submitted":a!=null?"In progress":now()>e.finish()?"Absent":"Not started");row.put("score",a==null||!a.completed()?null:a.score());row.put("warningCount",a==null?0:a.warnings());row.put("needsReview",a!=null&&a.needsReview());students.add(row);
   }Map<String,Object> x=ApiMapper.exam(e);x.put("results",students);out.add(x);}
  return out;
 }
}