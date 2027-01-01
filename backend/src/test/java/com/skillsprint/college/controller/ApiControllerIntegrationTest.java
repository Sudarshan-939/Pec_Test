package com.skillsprint.college.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;import org.springframework.boot.test.web.server.LocalServerPort;
import java.net.*;import java.net.http.*;import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,properties={"skillsprint.db-path=:memory:"})
class ApiControllerIntegrationTest {
 @Autowired com.skillsprint.college.config.AppSettings settings;
 @LocalServerPort int port;@Autowired ObjectMapper json;
 private final HttpClient http=HttpClient.newHttpClient();
 private HttpResponse<String> call(String route,String body,String cookie,String origin)throws Exception{
  var b=HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+"/api/"+route));if(cookie!=null)b.header("Cookie",cookie);if(origin!=null)b.header("Origin",origin);
  if(body==null)b.GET();else b.header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(body));return http.send(b.build(),HttpResponse.BodyHandlers.ofString());
 }
 private String login(String id)throws Exception{var r=call("login",json.writeValueAsString(Map.of("id",id,"password",settings.localDemoPassword())),null,null);assertEquals(200,r.statusCode());assertFalse(r.body().contains("hash"));String c=r.headers().firstValue("Set-Cookie").orElseThrow();assertTrue(c.contains("HttpOnly"));assertTrue(c.contains("SameSite=Strict"));return c.split(";")[0];}
 @Test void authOriginAndRoleIsolation()throws Exception{
  assertEquals(401,call("dashboard",null,null,null).statusCode());assertEquals(403,call("login","{}",null,"https://different.invalid").statusCode());
  String student=login("STU001"),mentor=login("MENTOR01"),hod=login("HOD01"),principal=login("PRINCIPAL");
  var dash=json.readTree(call("dashboard",null,student,null).body());assertEquals(20,dash.path("sections").size());assertTrue(dash.has("progress"));
  assertEquals(403,call("users","{}",student,null).statusCode());assertEquals(403,call("users","not-json",student,null).statusCode());assertEquals(403,call("practice","not-json",mentor,null).statusCode());assertEquals(404,call("not-a-route",null,student,null).statusCode());assertEquals(403,call("users","{}",hod,null).statusCode());
  var questions=call("practice","{\"section\":\"s1\",\"difficulty\":\"Hard\"}",student,null);assertEquals(200,questions.statusCode());assertEquals(10,json.readTree(questions.body()).size());assertFalse(json.readTree(questions.body()).get(0).has("answer"));
  assertEquals(403,call("practice","{}",mentor,null).statusCode());assertEquals(2,json.readTree(call("dashboard",null,hod,null).body()).path("students").size());assertEquals(3,json.readTree(call("dashboard",null,principal,null).body()).path("students").size());
  assertEquals(200,call("logout","{}",student,null).statusCode());assertEquals(401,call("me",null,student,null).statusCode());
 }
}