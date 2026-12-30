package com.skillsprint.college.controller;
import com.skillsprint.college.service.RegistrationService;import com.skillsprint.college.security.SessionFilter;import com.skillsprint.college.util.JsonCodec;
import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api") public class RegistrationController {
 private final RegistrationService registrations;private final JsonCodec json;public RegistrationController(RegistrationService registrations,JsonCodec json){this.registrations=registrations;this.json=json;}
 @GetMapping("/registration-options") public Object options()throws Exception{return registrations.options();}
 @PostMapping("/register") public Object register(HttpServletRequest req)throws Exception{return registrations.register(json.body(req),req.getRemoteAddr());}
 @GetMapping("/registrations") public Object list(HttpServletRequest req)throws Exception{return registrations.list(SessionFilter.user(req));}
 @PostMapping("/registrations/{id:[A-Z0-9_-]+}/review") public Object review(@PathVariable String id,HttpServletRequest req)throws Exception{return registrations.review(SessionFilter.user(req),id,json.body(req).get("approve"));}
}