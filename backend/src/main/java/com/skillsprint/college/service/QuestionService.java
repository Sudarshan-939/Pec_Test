package com.skillsprint.college.service;
import com.skillsprint.college.config.QuestionBankConfig;import com.skillsprint.college.dto.Requests.CreateQuestion;import com.skillsprint.college.entity.*;
import com.skillsprint.college.repository.QuestionRepository;import com.skillsprint.college.security.RolePolicy;import org.springframework.stereotype.Service;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Service public class QuestionService {
 private final QuestionRepository questions;private final QuestionBankConfig bank;private final RolePolicy policy;
 public QuestionService(QuestionRepository questions,QuestionBankConfig bank,RolePolicy policy){this.questions=questions;this.bank=bank;this.policy=policy;}
 public void authorizeCreate(User u){policy.require(u,"mentor","hod");}
 public Map<String,Object> create(User u,CreateQuestion b)throws Exception{
  policy.require(u,"mentor","hod");if(!bank.containsSection(b.section())||b.prompt().isBlank()||b.options().size()!=4||b.options().stream().anyMatch(String::isBlank)||new HashSet<>(b.options()).size()!=4||!integer(b.answer())||n(b.answer())<0||n(b.answer())>3||b.explanation().isBlank())fail(400,"Complete all question fields.");
  questions.save(new Question(obj("id",UUID.randomUUID().toString(),"section",b.section(),"prompt",b.prompt(),"options",b.options(),"answer",b.answer(),"explanation",b.explanation(),"difficulty","Custom")));return obj("ok",true);
 }
}