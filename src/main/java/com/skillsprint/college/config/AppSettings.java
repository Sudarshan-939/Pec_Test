package com.skillsprint.college.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Component public class AppSettings {
 private final String path;
 private final boolean production;
 public AppSettings(@Value("${skillsprint.db-path:data/college.sqlite}") String path,@Value("${skillsprint.production:false}") boolean production){this.path=path;this.production=production||"production".equals(System.getenv("NODE_ENV"));}
 public String dbPath(){return path;}
 public boolean production(){return production;}
 public String principalPassword(){return System.getenv("PRINCIPAL_PASSWORD");}
}