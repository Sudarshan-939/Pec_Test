package com.skillsprint.college.config;
import com.skillsprint.college.repository.SqliteStore;
import org.springframework.context.annotation.*;
@Configuration public class DatabaseConfig {
 @Bean(destroyMethod="close") public SqliteStore sqliteStore(AppSettings settings)throws Exception{return new SqliteStore(settings.dbPath());}
}