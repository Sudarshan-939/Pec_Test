package com.skillsprint.college.controller;
import com.skillsprint.college.config.AppSettings;
import org.springframework.web.bind.annotation.*;import static com.skillsprint.college.util.Values.*;
@RestController public class PublicConfigController{
 private final AppSettings settings;public PublicConfigController(AppSettings s){this.settings=s;}
 @GetMapping("/api/public-config") public Object config(){String demo=settings.localDemoPassword();return obj("demo",demo!=null,"demoPassword",demo,"hosted",settings.hosted(),"cameraRelay",!settings.hosted(),"reviewOnly",settings.hosted());}
}