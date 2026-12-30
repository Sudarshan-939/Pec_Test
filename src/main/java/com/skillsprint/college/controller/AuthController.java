package com.skillsprint.college.controller;
import com.skillsprint.college.dto.Requests.Login;import com.skillsprint.college.mapper.ApiMapper;import com.skillsprint.college.security.*;import com.skillsprint.college.util.JsonCodec;
import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
import static com.skillsprint.college.util.Values.*;
@RestController @RequestMapping("/api") public class AuthController {
 private final SessionService sessions;private final JsonCodec json;private final com.skillsprint.college.service.ProctorService proctor;public AuthController(SessionService sessions,JsonCodec json,com.skillsprint.college.service.ProctorService proctor){this.sessions=sessions;this.json=json;this.proctor=proctor;}
 @PostMapping("/login") public Object login(HttpServletRequest req,HttpServletResponse res)throws Exception{var result=sessions.login(Login.of(json.body(req)),req.getRemoteAddr());res.setHeader("Set-Cookie",sessions.cookie(result.token(),false));return ApiMapper.publicUser(result.user());}
 @PostMapping("/logout") public Object logout(HttpServletRequest req,HttpServletResponse res)throws Exception{proctor.clearUser(SessionFilter.user(req).id());sessions.logout(req);res.setHeader("Set-Cookie",sessions.cookie("",true));return obj("ok",true);}
 @RequestMapping("/me") public Object me(HttpServletRequest req){return ApiMapper.publicUser(SessionFilter.user(req));}
}