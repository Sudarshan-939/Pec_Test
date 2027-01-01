package com.skillsprint.college.service;
import com.skillsprint.college.entity.*;import com.skillsprint.college.repository.*;import com.skillsprint.college.security.RolePolicy;import org.springframework.stereotype.Service;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Service public class ProctorViolationService {
 private final SqliteStore db;private final ExamRepository exams;private final AttemptRepository attempts;private final UserRepository users;private final RolePolicy policy;private final ProctorEventRepository events;private final ProctorService camera;
 public ProctorViolationService(SqliteStore db,ExamRepository exams,AttemptRepository attempts,UserRepository users,RolePolicy policy,ProctorEventRepository events,ProctorService camera){this.db=db;this.exams=exams;this.attempts=attempts;this.users=users;this.policy=policy;this.events=events;this.camera=camera;}
 public Object observe(User u,String exam,Map<String,Object> body)throws Exception{
  policy.require(u,"student");Exam e=exams.find(exam);if(e==null||!e.cameraEnabled()||!policy.matches(e,u)||now()<e.start()||now()>=e.finish())fail(404,"Proctoring session unavailable");
  Attempt a=attempts.find(exam,u.id());if(a==null||a.completed())fail(409,"No active attempt");String type=str(body.get("category"));if(!ViolationPolicy.TYPES.contains(type))fail(400,"Unknown observation");
  if(!type.equals("unavailable")&&!type.equals("calibrating")&&!camera.activeFrame(exam,u.id()))type="unavailable";
  if(type.equals("phone_visible")||type.equals("face_outside")){Object confidence=body.get("confidence");if(!(confidence instanceof Number num)||num.doubleValue()<.70||num.doubleValue()>1.0)type="calibrating";}
  final String category=type;return db.transaction(()->{var before=events.find(exam,u.id());var result=ViolationPolicy.sample(before,category,now());var state=result.state();if(db.postgres()&&state.cancelled())state=new ViolationPolicy.State(state.category(),state.since(),state.lastSeen(),state.samples(),state.latched(),state.clearSince(),state.warnings(),state.lastWarning(),false,true);events.save(exam,u.id(),state);
   if(result.event()!=null)events.event(exam,u.id(),result.event(),state.warnings(),now(),null,null);
   if(state.cancelled())camera.clearAttempt(exam,u.id());return obj("warningCount",state.warnings(),"cancelled",state.cancelled(),"needsReview",state.needsReview(),"event",result.event(),"reviewOnly",db.postgres());});
 }
 private Exam authorized(User u,String exam,String student)throws Exception{policy.require(u,"mentor","hod");Exam e=exams.find(exam);User target=users.find(student);if(e==null||!e.cameraEnabled()||!same(e.owner(),u.id())||!policy.matches(e,u)||target==null||!target.hasRole("student")||!policy.matches(e,target))fail(404,"Review unavailable");return e;}
 public Object timeline(User u,String exam,String student)throws Exception{authorized(u,exam,student);var s=events.find(exam,student);return obj("warningCount",s.warnings(),"cancelled",s.cancelled(),"needsReview",s.needsReview(),"events",events.events(exam,student));}
 public Object reopen(User u,String exam,String student,Map<String,Object> b)throws Exception{
  Exam e=authorized(u,exam,student);String note=clean(b.get("reason"));if(note.length()<5||note.length()>300)fail(400,"Enter a review reason (5-300 characters)");
  if(now()>=e.finish())fail(409,"Exam closed. Assign a new assessment after review.");Attempt a=attempts.find(exam,student);if(a==null||a.completed())fail(409,"Attempt cannot be reopened");
  return db.transaction(()->{var s=events.find(exam,student);if(!s.cancelled())fail(409,"This attempt is not cancelled");events.event(exam,student,"mentor_reopened",s.warnings(),now(),u.id(),note);events.save(exam,student,ViolationPolicy.initial());return obj("ok",true);});
 }
}