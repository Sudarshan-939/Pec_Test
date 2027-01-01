package com.skillsprint.college.config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
@Component public class AppSettings {
 private final String path;
 private final boolean production;private final boolean hosted;private final boolean postgresTls;
 private volatile String localDemoPassword;
 public AppSettings(@Value("${skillsprint.db-path:data/college.sqlite}") String path,@Value("${skillsprint.production:false}") boolean production,@Value("${skillsprint.hosted:false}") boolean hosted,@Value("${skillsprint.postgres-tls:true}") boolean postgresTls,@Value("${LOCAL_DEMO_PASSWORD:}") String localDemoPassword){this.localDemoPassword=localDemoPassword.isBlank()?null:localDemoPassword;this.hosted=hosted;this.postgresTls=postgresTls;this.path=path;this.production=production||"production".equals(System.getenv("NODE_ENV"));}
 public String dbPath(){return path;}
 public boolean production(){return production||hosted;}public boolean hosted(){return hosted;}public boolean postgresTls(){return postgresTls;}public String databaseUrl(){String url=System.getenv("DATABASE_URL");return url==null||url.isBlank()?System.getenv("POSTGRES_URL"):url;}
 public String principalPassword(){return System.getenv("PRINCIPAL_PASSWORD");}
 public String localDemoPassword(){return production()?null:localDemoPassword;}
 public void setLocalDemoPassword(String value){if(!production())localDemoPassword=value;}
}