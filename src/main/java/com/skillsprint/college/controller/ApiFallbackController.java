package com.skillsprint.college.controller;
import org.springframework.web.bind.annotation.*;import static com.skillsprint.college.util.Values.*;
@RestController public class ApiFallbackController {
 @RequestMapping("/api/**") public Object fallback(){fail(404,"Not found");return null;}
}