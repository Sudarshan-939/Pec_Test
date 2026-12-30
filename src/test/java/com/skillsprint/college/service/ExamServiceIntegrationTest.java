package com.skillsprint.college.service;
import com.skillsprint.college.repository.*;import com.skillsprint.college.entity.*;import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;import org.springframework.boot.test.context.SpringBootTest;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.NONE,properties={"skillsprint.db-path=:memory:"})
class ExamServiceIntegrationTest {
 @Autowired SqliteStore db;@Autowired ExamRepository exams;@Autowired AttemptRepository attempts;@Autowired QuestionRepository questions;@Autowired ExamService service;
 @Test void expiryAutomaticallyScoresStoredAnswersOnly()throws Exception{synchronized(db.lock()){Question q=questions.practice("STU001","s1","Hard",1).getFirst();String id=UUID.randomUUID().toString();long now=System.currentTimeMillis();exams.save(new Exam(id,"Expiry fixture","s1","CSE-AIML","III-A","MENTOR01",now-2000,now-1000,List.of(q.id())));attempts.start(id,"STU001",now-1500);Attempt started=attempts.find(id,"STU001");attempts.saveAnswers(started,Map.of(q.id(),q.answer()));service.expire();Attempt a=attempts.find(id,"STU001");assertTrue(a.completed());assertEquals(1,a.score());service.expire();assertEquals(a.submitted(),attempts.find(id,"STU001").submitted());}}
}