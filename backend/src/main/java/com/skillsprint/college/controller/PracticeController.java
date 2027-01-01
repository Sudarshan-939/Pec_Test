package com.skillsprint.college.controller;
import com.skillsprint.college.dto.Requests.*;import com.skillsprint.college.security.SessionFilter;import com.skillsprint.college.service.PracticeService;import com.skillsprint.college.util.JsonCodec;
import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/practice") public class PracticeController {
 private final PracticeService service;private final JsonCodec json;public PracticeController(PracticeService service,JsonCodec json){this.service=service;this.json=json;}
 @PostMapping public Object begin(HttpServletRequest req)throws Exception{service.authorizeBegin(SessionFilter.user(req));return service.begin(SessionFilter.user(req),Practice.of(json.body(req)));}
 @PostMapping("/hint") public Object hint(HttpServletRequest req)throws Exception{return service.hint(SessionFilter.user(req),com.skillsprint.college.util.Values.str(json.body(req).get("id")));}
 @PostMapping("/answer") public Object answer(HttpServletRequest req)throws Exception{service.authorizeAnswer(SessionFilter.user(req));return service.answer(SessionFilter.user(req),Answer.of(json.body(req)));}
}