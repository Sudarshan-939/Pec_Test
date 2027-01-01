package com.skillsprint.college.repository;
import com.skillsprint.college.config.DatabaseInitializer;
import com.skillsprint.college.entity.Question;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.NONE,properties={"skillsprint.db-path=:memory:"})
class RepositoryIntegrationTest {
 @Autowired SqliteStore db;@Autowired QuestionRepository questions;@Autowired PracticeRepository practice;@Autowired UserRepository users;@Autowired DatabaseInitializer initializer;
 @Test void canonicalBankAndIdempotentMigrations()throws Exception{synchronized(db.lock()){long active=questions.activeCount();assertEquals(12000,active);for(String level:List.of("Easy","Medium","Hard")){List<Question> q=questions.practice("STU001","s19",level,200);assertEquals(200,q.size());assertEquals(200,q.stream().map(Question::id).distinct().count());assertTrue(q.stream().allMatch(v->level.equals(v.data().get("difficulty"))));}initializer.init();assertEquals(active,questions.activeCount());assertNotNull(users.find("STU001"));}}
 @Test void practiceUpsertRetainsOneLatestAttempt()throws Exception{synchronized(db.lock()){Question q=questions.practice("STU001","s1","Easy",1).getFirst();practice.record("STU001",q.id(),true);practice.record("STU001",q.id(),false);var row=db.one("SELECT COUNT(*) n,SUM(correct) correct FROM practice WHERE user_id=? AND question=?","STU001",q.id());assertEquals(1,((Number)row.get("n")).intValue());assertEquals(0,((Number)row.get("correct")).intValue());}}
}