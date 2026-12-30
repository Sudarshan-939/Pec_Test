package com.skillsprint.college.service;
import com.skillsprint.college.entity.*;import com.skillsprint.college.repository.*;import com.skillsprint.college.security.RolePolicy;
import org.springframework.stereotype.Service;import org.springframework.scheduling.annotation.Scheduled;
import javax.imageio.ImageIO;import javax.imageio.stream.MemoryCacheImageInputStream;import java.io.*;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Service public class ProctorService {
 private record Key(String exam,String student){}
 private record Frame(String status,String image,long seen){}
 private final Map<Key,Frame> frames=new HashMap<>();
 private final SqliteStore db;private final ExamRepository exams;private final AttemptRepository attempts;private final UserRepository users;private final RolePolicy policy;
 public ProctorService(SqliteStore db,ExamRepository exams,AttemptRepository attempts,UserRepository users,RolePolicy policy){this.db=db;this.exams=exams;this.attempts=attempts;this.users=users;this.policy=policy;}
 private boolean live(Exam e){return e!=null&&e.cameraEnabled()&&e.start()<=now()&&e.finish()>now();}
 public Object update(User u,String id,Map<String,Object> body)throws Exception{
  policy.require(u,"student");Exam e=exams.find(id);if(!live(e)||!policy.matches(e,u))fail(404,"Camera session unavailable");
  Attempt a=attempts.find(id,u.id());if(a==null||a.completed()||a.cancelled())fail(409,"No active exam attempt");
  String status=str(body.get("status"));if(!List.of("active","denied","stopped").contains(status))fail(400,"Invalid camera status");
  if(db.postgres()){if(body.containsKey("image"))fail(400,"Hosted pilot does not receive camera images.");db.run("DELETE FROM camera_presence WHERE seen<?",now()-12000);db.run("INSERT INTO camera_presence VALUES(?,?,?,?) ON CONFLICT(exam,student) DO UPDATE SET status=excluded.status,seen=excluded.seen",id,u.id(),status,now());return obj("ok",true);}Key key=new Key(id,u.id());Frame old=frames.get(key);String image=null;
  if(status.equals("active")){
   if(old!=null&&old.status.equals("active")&&now()-old.seen<1500)return obj("ok",true);
   String supplied=str(body.get("image"));String prefix="data:image/jpeg;base64,";
   if(!supplied.startsWith(prefix)||supplied.length()>90000)fail(400,"Invalid camera image");
   try{byte[] bytes=Base64.getDecoder().decode(supplied.substring(prefix.length()));if(bytes.length>64000||bytes.length<4||(bytes[0]&255)!=255||(bytes[1]&255)!=216)throw new IOException();
    try(var input=new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))){var readers=ImageIO.getImageReaders(input);if(!readers.hasNext())throw new IOException();var reader=readers.next();try{reader.setInput(input,true,true);if(reader.getWidth(0)>640||reader.getHeight(0)>480)throw new IOException();}finally{reader.dispose();}}
    image=prefix+Base64.getEncoder().encodeToString(bytes);
   }catch(Exception x){fail(400,"Invalid camera image");}
  }
  purge();if(frames.size()>=1000&&!frames.containsKey(key))fail(429,"Camera monitor is busy");frames.put(key,new Frame(status,image,now()));return obj("ok",true);
 }
 public Object views(User u,String id)throws Exception{
  policy.require(u,"mentor","hod");Exam e=exams.find(id);if(e==null||!e.cameraEnabled()||!same(e.owner(),u.id())||!policy.matches(e,u))fail(404,"Camera monitor unavailable");
  purge();List<Map<String,Object>> out=new ArrayList<>();for(User s:users.studentsIn(e.dept())){
   if(!policy.matches(e,s))continue;Attempt a=attempts.find(id,s.id());Frame f=presence(id,s.id());String state=a!=null&&a.cancelled()?"Cancelled - review":a!=null&&a.completed()?"Submitted":!live(e)?"Closed":a==null?"Not started":f==null?"Offline / awaiting consent":switch(f.status){case "active"->"Live";case "denied"->"Denied";default->"Stopped";};
   out.add(obj("id",s.id(),"name",s.name(),"status",state,"image",state.equals("Live")?f.image:null,"warningCount",a==null?0:a.warnings(),"needsReview",a!=null&&a.needsReview()));
  }return obj("title",e.title(),"live",live(e),"students",out,"cameraRelay",!db.postgres(),"reviewOnly",db.postgres());
 }
 private Frame presence(String exam,String student)throws Exception{if(!db.postgres())return frames.get(new Key(exam,student));var r=db.one("SELECT status,seen FROM camera_presence WHERE exam=? AND student=? AND seen>?",exam,student,now()-12000);return r==null?null:new Frame(str(r.get("status")),null,n(r.get("seen")));}
 public boolean activeFrame(String exam,String student)throws Exception{purge();Frame f=presence(exam,student);return f!=null&&f.status.equals("active");}
 public void clearAttempt(String exam,String student)throws Exception{if(db.postgres())db.run("DELETE FROM camera_presence WHERE exam=? AND student=?",exam,student);else frames.remove(new Key(exam,student));}
 public void clearUser(String id)throws Exception{if(db.postgres())db.run("DELETE FROM camera_presence WHERE student=?",id);else frames.keySet().removeIf(k->k.student.equals(id));}
 private void purge(){frames.entrySet().removeIf(x->now()-x.getValue().seen>12000);}
 @Scheduled(fixedDelay=3000) public void sweep(){if(db.postgres())return;synchronized(db.lock()){purge();}}
}
