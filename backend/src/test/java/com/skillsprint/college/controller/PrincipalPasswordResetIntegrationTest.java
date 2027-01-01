package com.skillsprint.college.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.skillsprint.college.config.AppSettings;
import com.skillsprint.college.entity.User;
import com.skillsprint.college.repository.*;
import com.skillsprint.college.security.PasswordService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.URI;import java.net.http.*;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"skillsprint.db-path=:memory:","spring.application.name=PrincipalPasswordResetTest"})
class PrincipalPasswordResetIntegrationTest {
 @LocalServerPort int port;@Autowired ObjectMapper json;@Autowired AppSettings settings;@Autowired SqliteStore db;@Autowired UserRepository users;@Autowired PasswordService passwords;
 final HttpClient http=HttpClient.newHttpClient();
 HttpResponse<String> call(String path,Map<String,Object> body,String cookie)throws Exception{
  var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/"+path));if(cookie!=null)b.header("Cookie",cookie);
  if(body==null)b.GET();else b.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));return http.send(b.build(),HttpResponse.BodyHandlers.ofString());
 }
 String login(String id,String pw)throws Exception{var r=call("login",Map.of("id",id,"password",pw),null);assertEquals(200,r.statusCode());return r.headers().firstValue("Set-Cookie").orElseThrow().split(";")[0];}
 @Test void actingPrincipalConfirmationAndTargetSessionRevocation()throws Exception{
  String principalPw=settings.localDemoPassword(),secondPw=passwords.randomHex(16),newPw=passwords.randomHex(16).substring(0,5),salt=passwords.randomHex(16);
  synchronized(db.lock()){users.save(new User("ALT_PRINCIPAL","Synthetic principal","principal","ALL","ALL",salt,passwords.hash(secondPw,salt)));}
  String principal=login("PRINCIPAL",principalPw),second=login("ALT_PRINCIPAL",secondPw),student=login("STU001",principalPw);
  String route="users/ALT_PRINCIPAL/reset-password";
  assertEquals(403,call(route,Map.of("password",newPw,"currentPassword",principalPw),student).statusCode());
  assertEquals(400,call(route,Map.of("password",newPw),principal).statusCode());
  assertEquals(403,call(route,Map.of("password",newPw,"currentPassword",secondPw),principal).statusCode());
  assertEquals(200,call("me",null,second).statusCode());
  var result=call(route,Map.of("password",newPw,"currentPassword",principalPw),principal);
  assertEquals(200,result.statusCode());assertFalse(json.readTree(result.body()).get("signedOut").asBoolean());
  assertEquals(401,call("me",null,second).statusCode());assertEquals(200,call("me",null,principal).statusCode());
  assertEquals(401,call("login",Map.of("id","ALT_PRINCIPAL","password",secondPw),null).statusCode());assertNotNull(login("ALT_PRINCIPAL",newPw));
  for(int i=0;i<5;i++)assertEquals(403,call(route,Map.of("password",newPw,"currentPassword",passwords.randomHex(16)),principal).statusCode());
  assertEquals(429,call(route,Map.of("password",newPw,"currentPassword",principalPw),principal).statusCode());
 }
}
