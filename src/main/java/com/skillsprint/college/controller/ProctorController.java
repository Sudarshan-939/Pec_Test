package com.skillsprint.college.controller;
import com.skillsprint.college.service.ProctorService;import com.skillsprint.college.security.SessionFilter;import com.skillsprint.college.util.JsonCodec;
import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/exams/{id:[a-f0-9-]+}/camera") public class ProctorController {
 private final ProctorService service;private final JsonCodec json;
 public ProctorController(ProctorService service,JsonCodec json){this.service=service;this.json=json;}
 @PostMapping public Object update(@PathVariable String id,HttpServletRequest req)throws Exception{return service.update(SessionFilter.user(req),id,json.body(req));}
 @GetMapping public Object views(@PathVariable String id,HttpServletRequest req)throws Exception{return service.views(SessionFilter.user(req),id);}
}