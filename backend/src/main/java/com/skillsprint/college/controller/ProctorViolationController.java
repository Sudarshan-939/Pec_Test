package com.skillsprint.college.controller;
import com.skillsprint.college.service.ProctorViolationService;import com.skillsprint.college.security.SessionFilter;import com.skillsprint.college.util.JsonCodec;
import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/exams/{id:[a-f0-9-]+}/proctor") public class ProctorViolationController{
 private final ProctorViolationService service;private final JsonCodec json;public ProctorViolationController(ProctorViolationService service,JsonCodec json){this.service=service;this.json=json;}
 @PostMapping("/observe") public Object observe(@PathVariable String id,HttpServletRequest req)throws Exception{return service.observe(SessionFilter.user(req),id,json.body(req));}
 @GetMapping("/{student}/review") public Object review(@PathVariable String id,@PathVariable String student,HttpServletRequest req)throws Exception{return service.timeline(SessionFilter.user(req),id,student);}
 @PostMapping("/{student}/reopen") public Object reopen(@PathVariable String id,@PathVariable String student,HttpServletRequest req)throws Exception{return service.reopen(SessionFilter.user(req),id,student,json.body(req));}
}