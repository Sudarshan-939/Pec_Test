package com.skillsprint.college;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
@SpringBootApplication @EnableScheduling
public class CollegeApplication {
 public static void main(String[] args)throws Exception{if(args.length==1&&args[0].equals("--migrate-sqlite")){try{com.skillsprint.college.util.MigrationCli.run(System.getenv());}catch(IllegalStateException e){System.err.println("Migration stopped: "+e.getMessage());System.exit(1);}catch(Exception e){if("LOCAL_TEST_ONLY".equals(System.getenv("MIGRATION_TLS_MODE")))throw e;System.err.println("Migration stopped safely: "+e.getClass().getSimpleName()+". No sensitive error details printed.");System.exit(1);}return;}SpringApplication.run(CollegeApplication.class,args);}
}