package com.skillsprint.college.controller;
import com.fasterxml.jackson.databind.ObjectMapper;import com.skillsprint.college.repository.*;import com.skillsprint.college.service.ViolationPolicy.State;
import org.junit.jupiter.api.Test;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.*;import java.net.http.*;import java.util.*;import java.awt.image.BufferedImage;import java.io.ByteArrayOutputStream;import javax.imageio.ImageIO;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"skillsprint.db-path=:memory:","spring.application.name=ProctorPolicyTest"})
class ProctorPolicyIntegrationTest{
 @Autowired com.skillsprint.college.config.AppSettings settings;
 @LocalServerPort int port;@Autowired ObjectMapper json;@Autowired ProctorEventRepository events;@Autowired SqliteStore db;@Autowired AttemptRepository attempts;
 final HttpClient http=HttpClient.newHttpClient();
 private HttpResponse<String> call(String path,Object body,String cookie)throws Exception{var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/"+path));if(cookie!=null)b.header("Cookie",cookie);if(body==null)b.GET();else b.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));return http.send(b.build(),HttpResponse.BodyHandlers.ofString());}
 private String login(String id)throws Exception{var r=call("login",Map.of("id",id,"password",settings.localDemoPassword()),null);assertEquals(200,r.statusCode());return r.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];}
 @Test void scopedProvisionalCancellationAndReview()throws Exception{
  String student=login("STU001"),mentor=login("MENTOR01"),other=login("STU003"),hod=login("HOD01");
  var create=call("exams",Map.of("title","Proctor test","section","s1","difficulty","Medium","count",2,"duration",5,"cameraEnabled",true),mentor);assertEquals(200,create.statusCode());String id=json.readTree(create.body()).path("id").asText(),path="exams/"+id+"/";var start=call(path+"start",Map.of(),student);assertEquals(200,start.statusCode());String qid=json.readTree(start.body()).path("questions").get(0).path("id").asText();assertEquals(200,call(path+"answer",Map.of("id",qid,"choice",0),student).statusCode());
  assertEquals(404,call(path+"proctor/observe",Map.of("category","face_missing"),other).statusCode());assertEquals(403,call(path+"proctor/observe",Map.of("category","face_missing"),mentor).statusCode());assertEquals(404,call(path+"proctor/STU001/review",null,hod).statusCode());
  // Technical failure does not increment warnings; camera images are temporary only.
  var technical=json.readTree(call(path+"proctor/observe",Map.of("category","unavailable"),student).body());assertEquals(0,technical.path("warningCount").asInt());assertTrue(technical.path("needsReview").asBoolean());
  ByteArrayOutputStream bytes=new ByteArrayOutputStream();ImageIO.write(new BufferedImage(16,16,BufferedImage.TYPE_INT_RGB),"jpeg",bytes);String frame="data:image/jpeg;base64,"+Base64.getEncoder().encodeToString(bytes.toByteArray());
  assertEquals(200,call(path+"camera",Map.of("status","active","image",frame),student).statusCode());
  for(int i=0;i<4;i++){long t=System.currentTimeMillis(); synchronized(db.lock()){events.save(id,"STU001",new State("phone_visible",t-6000,t-1300,4,false,0,i,t-12000,false,false));}var answer=call(path+"proctor/observe",Map.of("category","phone_visible","confidence",.95),student);assertEquals(200,answer.statusCode());var r=json.readTree(answer.body());assertEquals(i+1,r.path("warningCount").asInt());assertEquals(i==3,r.path("cancelled").asBoolean());}
  var persisted=events.find(id,"STU001");assertTrue(persisted.cancelled());assertEquals(4,persisted.warnings());
  var denied=call(path+"submit",Map.of(),student);assertTrue(json.readTree(denied.body()).path("cancelled").asBoolean());assertFalse(json.readTree(denied.body()).has("score"));assertFalse(json.readTree(denied.body()).has("answerSheet"));
  var a=attempts.find(id,"STU001");assertFalse(a.completed());assertNull(a.score());assertEquals(0,((Number)a.answers().get(qid)).intValue());
  var timeline=json.readTree(call(path+"proctor/STU001/review",null,mentor).body());assertEquals(5,timeline.path("events").size());assertTrue(timeline.path("cancelled").asBoolean());assertFalse(timeline.toString().contains("data:image"));
  assertEquals(404,call(path+"proctor/STU001/reopen",Map.of("reason","Review completed"),hod).statusCode());assertEquals(200,call(path+"proctor/STU001/reopen",Map.of("reason","Reviewed technical and framing conditions"),mentor).statusCode());var resumed=json.readTree(call(path+"start",Map.of(),student).body());assertEquals(0,resumed.path("warningCount").asInt());assertEquals(0,resumed.path("answers").path(qid).asInt());assertTrue(json.readTree(call(path+"submit",Map.of(),student).body()).path("submitted").asBoolean());
 }
}