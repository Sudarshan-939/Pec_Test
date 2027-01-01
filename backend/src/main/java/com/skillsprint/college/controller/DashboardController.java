package com.skillsprint.college.controller;
import com.skillsprint.college.security.SessionFilter;import com.skillsprint.college.service.DashboardService;
import jakarta.servlet.http.*;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api") public class DashboardController {
 private final DashboardService service;public DashboardController(DashboardService service){this.service=service;}
 @RequestMapping("/dashboard") public Object dashboard(HttpServletRequest req)throws Exception{return service.dashboard(SessionFilter.user(req));}
}