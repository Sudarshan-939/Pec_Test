package com.skillsprint.college.controller;
import com.skillsprint.college.dto.Requests.*;import com.skillsprint.college.security.SessionFilter;import com.skillsprint.college.service.ExamService;import com.skillsprint.college.util.JsonCodec;
import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/exams") public class ExamController {
 private final ExamService service;private final JsonCodec json;public ExamController(ExamService service,JsonCodec json){this.service=service;this.json=json;}
 @PostMapping public Object create(HttpServletRequest req)throws Exception{service.authorizeCreate(SessionFilter.user(req));return service.create(SessionFilter.user(req),CreateExam.of(json.body(req)));}
 @PostMapping("/{id:[a-f0-9-]+}/start") public Object start(@PathVariable String id,HttpServletRequest req)throws Exception{service.authorizeAttempt(SessionFilter.user(req),id);json.body(req);return service.start(SessionFilter.user(req),id);}
 @PostMapping("/{id:[a-f0-9-]+}/answer") public Object answer(@PathVariable String id,HttpServletRequest req)throws Exception{service.authorizeAttempt(SessionFilter.user(req),id);return service.answer(SessionFilter.user(req),id,Answer.of(json.body(req)));}
 @PostMapping("/{id:[a-f0-9-]+}/submit") public Object submit(@PathVariable String id,HttpServletRequest req)throws Exception{service.authorizeAttempt(SessionFilter.user(req),id);json.body(req);return service.submit(SessionFilter.user(req),id);}
}