package com.skillsprint.college.controller;
import com.fasterxml.jackson.databind.ObjectMapper;import com.fasterxml.jackson.databind.JsonNode;
import com.skillsprint.college.config.AppSettings;import com.skillsprint.college.repository.SqliteStore;import com.skillsprint.college.security.PasswordService;
import org.junit.jupiter.api.Test;import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;import java.net.http.*;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"skillsprint.db-path=:memory:","spring.application.name=AccountDirectoryTest"})
class AccountDirectoryIntegrationTest {
 @LocalServerPort int port;@Autowired ObjectMapper json;@Autowired AppSettings settings;@Autowired SqliteStore db;@Autowired PasswordService passwords;
 final HttpClient http=HttpClient.newHttpClient();
 HttpResponse<String> call(String path,Map<String,Object> body,String cookie)throws Exception{var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/"+path));if(cookie!=null)b.header("Cookie",cookie);if(body==null)b.GET();else b.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));return http.send(b.build(),HttpResponse.BodyHandlers.ofString());}
 String login(String id)throws Exception{var r=call("login",Map.of("id",id,"password",settings.localDemoPassword()),null);assertEquals(200,r.statusCode());return r.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];}
 @Test void principalOnlySafeGroupedDirectoryIsDynamic()throws Exception{
  String principal=login("PRINCIPAL");assertEquals(401,call("users/directory",null,null).statusCode());
  for(String id:List.of("STU001","MENTOR01","HOD01"))assertEquals(403,call("users/directory",null,login(id)).statusCode());
  var r=call("users/directory",null,principal);assertEquals(200,r.statusCode());JsonNode root=json.readTree(r.body());
  assertEquals(3,root.size());assertEquals(3,root.get("students").size());assertEquals(1,root.get("mentors").size());assertEquals(2,root.get("hods").size());
  for(String role:List.of("students","mentors","hods"))for(JsonNode account:root.get(role)){Set<String> keys=new HashSet<>();account.fieldNames().forEachRemaining(keys::add);assertEquals(Set.of("id","name","role","dept","cohort"),keys);assertNotEquals("PRINCIPAL",account.get("id").asText());}
  String escapedName="<img src=x onerror=alert(1)>";
  for(String role:List.of("student","mentor","hod"))assertEquals(200,call("users",Map.of("id","NEW_"+role.toUpperCase(),"name",escapedName,"role",role,"dept","AIML","cohort","II-B","password",passwords.randomHex(16)),principal).statusCode());
  JsonNode updated=json.readTree(call("users/directory",null,principal).body());
  for(String pair:List.of("students:student","mentors:mentor","hods:hod")){String[] sides=pair.split(":");JsonNode account=updated.get(sides[0]).get(0);assertEquals("NEW_"+sides[1].toUpperCase(),account.get("id").asText());assertEquals(escapedName,account.get("name").asText());assertEquals("AIML",account.get("dept").asText());assertEquals("II-B",account.get("cohort").asText());}
  synchronized(db.lock()){db.run("DELETE FROM sessions WHERE user_id IN (SELECT id FROM users WHERE role='mentor')");db.run("DELETE FROM users WHERE role='mentor'");}
  JsonNode empty=json.readTree(call("users/directory",null,principal).body());assertTrue(empty.get("mentors").isArray());assertEquals(0,empty.get("mentors").size());assertEquals(4,empty.get("students").size());assertEquals(3,empty.get("hods").size());
 }
}
