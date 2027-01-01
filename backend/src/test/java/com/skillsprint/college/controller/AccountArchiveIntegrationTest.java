package com.skillsprint.college.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsprint.college.config.AppSettings;
import com.skillsprint.college.repository.SqliteStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;import java.net.http.*;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"skillsprint.db-path=:memory:","spring.application.name=AccountArchiveTest"})
class AccountArchiveIntegrationTest {
 @LocalServerPort int port;@Autowired ObjectMapper json;@Autowired AppSettings settings;@Autowired SqliteStore db;
 final HttpClient http=HttpClient.newHttpClient();
 HttpResponse<String> call(String path,Map<String,Object> body,String cookie)throws Exception{var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/"+path));if(cookie!=null)b.header("Cookie",cookie);if(body==null)b.GET();else b.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));return http.send(b.build(),HttpResponse.BodyHandlers.ofString());}
 String login(String id)throws Exception{var r=call("login",Map.of("id",id,"password",settings.localDemoPassword()),null);assertEquals(200,r.statusCode());return r.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];}
 Map<String,Object> confirmation(String id){return Map.of("confirmation",id,"currentPassword",settings.localDemoPassword());}
 @Test void archiveOnlyAfterConfirmationAndPreserveHistory()throws Exception{
  String principal=login("PRINCIPAL"),student=login("STU001"),mentor=login("MENTOR01"),hod=login("HOD01");String route="users/STU001/delete";
  assertEquals(401,call(route,confirmation("STU001"),null).statusCode());
  for(String cookie:List.of(student,mentor,hod))assertEquals(403,call(route,confirmation("STU001"),cookie).statusCode());
  assertEquals(403,call("users/PRINCIPAL/delete",confirmation("PRINCIPAL"),principal).statusCode());
  assertEquals(404,call("users/UNKNOWN/delete",confirmation("UNKNOWN"),principal).statusCode());
  assertEquals(400,call(route,confirmation("STU002"),principal).statusCode());
  assertEquals(403,call(route,Map.of("confirmation","STU001","currentPassword","not-the-password"),principal).statusCode());
  long now=System.currentTimeMillis();synchronized(db.lock()){
   db.run("INSERT INTO exams(id,title,section,dept,cohort,owner,start,finish,ids,camera_enabled) VALUES(?,?,?,?,?,?,?,?,?,?)","archive-live","Live","percentages","CSE-AIML","III-A","MENTOR01",now-60000,now+60000,"[]",0);
   db.run("INSERT INTO attempts VALUES(?,?,?,?,?,?)","archive-live","STU001","{}",now-60000,now-50000,0);
  }
  assertEquals(409,call(route,confirmation("STU001"),principal).statusCode());
  assertEquals(409,call("users/MENTOR01/delete",confirmation("MENTOR01"),principal).statusCode());
  synchronized(db.lock()){db.run("UPDATE exams SET finish=? WHERE id=?",now-1000,"archive-live");}
  assertEquals(200,call(route,confirmation("STU001"),principal).statusCode());
  assertEquals(409,call(route,confirmation("STU001"),principal).statusCode());
  assertEquals(401,call("dashboard",null,student).statusCode());
  assertEquals(401,call("login",Map.of("id","STU001","password",settings.localDemoPassword()),null).statusCode());
  assertEquals(404,call("users/STU001/reset-password",Map.of("password","new-example"),principal).statusCode());
  assertEquals(409,call("users",Map.of("id","STU001","name","Reuse","role","student","dept","CSE-AIML","cohort","III-A","password","example123"),principal).statusCode());
  assertEquals(200,call("users/MENTOR01/delete",confirmation("MENTOR01"),principal).statusCode());
  assertEquals(200,call("users/HOD01/delete",confirmation("HOD01"),principal).statusCode());
  assertEquals(401,call("dashboard",null,mentor).statusCode());assertEquals(401,call("dashboard",null,hod).statusCode());
  var directory=json.readTree(call("users/directory",null,principal).body());assertEquals(2,directory.get("students").size());assertEquals(0,directory.get("mentors").size());assertEquals(1,directory.get("hods").size());
  var dashboard=json.readTree(call("dashboard",null,principal).body());assertTrue(dashboard.get("exams").toString().contains("STU001"));assertFalse(dashboard.get("students").toString().contains("STU001"));
  synchronized(db.lock()){assertEquals("PRINCIPAL",db.one("SELECT archived_by FROM archived_accounts WHERE user_id=?","STU001").get("archived_by"));assertNotNull(db.one("SELECT id FROM users WHERE id=?","STU001"));assertNotNull(db.one("SELECT score FROM attempts WHERE user_id=?","STU001"));}
 }
}
