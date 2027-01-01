package com.skillsprint.college.service;
import com.skillsprint.college.config.QuestionBankConfig;import com.skillsprint.college.entity.User;import com.skillsprint.college.mapper.ApiMapper;
import org.springframework.stereotype.Service;import java.util.*;import static com.skillsprint.college.util.Values.*;
@Service public class DashboardService {
 private final QuestionBankConfig bank;private final ExamService exams;private final PracticeService practice;private final UserService users;
 public DashboardService(QuestionBankConfig bank,ExamService exams,PracticeService practice,UserService users){this.bank=bank;this.exams=exams;this.practice=practice;this.users=users;}
 public Map<String,Object> dashboard(User u)throws Exception{
  if(u.hasRole("student"))return obj("user",ApiMapper.publicUser(u),"sections",bank.sections(),"exams",exams.studentDashboard(u),"progress",practice.progress(u),"now",now());
  return obj("user",ApiMapper.publicUser(u),"sections",bank.sections(),"exams",exams.staffDashboard(u),"students",users.visibleStudents(u).stream().map(ApiMapper::student).toList());
 }
}