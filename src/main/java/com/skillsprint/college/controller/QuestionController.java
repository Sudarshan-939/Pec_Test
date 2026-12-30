package com.skillsprint.college.controller;
import com.skillsprint.college.dto.Requests.CreateQuestion;import com.skillsprint.college.security.SessionFilter;import com.skillsprint.college.service.QuestionService;import com.skillsprint.college.util.JsonCodec;
import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/questions") public class QuestionController {
 private final QuestionService service;private final JsonCodec json;public QuestionController(QuestionService service,JsonCodec json){this.service=service;this.json=json;}
 @PostMapping public Object create(HttpServletRequest req)throws Exception{service.authorizeCreate(SessionFilter.user(req));return service.create(SessionFilter.user(req),CreateQuestion.of(json.body(req)));}
}