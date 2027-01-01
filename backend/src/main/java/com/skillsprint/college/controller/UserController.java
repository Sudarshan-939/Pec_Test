package com.skillsprint.college.controller;
import com.skillsprint.college.dto.Requests.Enroll;import com.skillsprint.college.security.SessionFilter;import com.skillsprint.college.service.UserService;import com.skillsprint.college.util.JsonCodec;import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/users") public class UserController {
 private final UserService service;private final JsonCodec json;public UserController(UserService service,JsonCodec json){this.service=service;this.json=json;}
 @PostMapping("/{id}/reset-password") public Object reset(@PathVariable String id,HttpServletRequest req)throws Exception{return service.reset(SessionFilter.user(req),id,com.skillsprint.college.util.Values.str(json.body(req).get("password")));}
 @PostMapping public Object enroll(HttpServletRequest req)throws Exception{service.authorizeEnrollment(SessionFilter.user(req));return service.enroll(SessionFilter.user(req),Enroll.of(json.body(req)));}
}