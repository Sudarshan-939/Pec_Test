package com.skillsprint.college.service;
import com.skillsprint.college.config.QuestionBankConfig;import com.skillsprint.college.dto.Requests.*;import com.skillsprint.college.entity.*;import com.skillsprint.college.mapper.ApiMapper;
import com.skillsprint.college.repository.*;import com.skillsprint.college.repository.RuntimeRepository.Run;import com.skillsprint.college.security.RolePolicy;import org.springframework.stereotype.Service;import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Service public class PracticeService {
 private final RuntimeRepository runs;private final PracticeRepository practice;private final QuestionRepository questions;private final QuestionBankConfig bank;private final RolePolicy policy;private final ExamService exams;
 public PracticeService(PracticeRepository practice,QuestionRepository questions,QuestionBankConfig bank,RolePolicy policy,ExamService exams,RuntimeRepository runs){this.runs=runs;this.practice=practice;this.questions=questions;this.bank=bank;this.policy=policy;this.exams=exams;}
 public void authorizeBegin(User u)throws Exception{policy.require(u,"student");if(exams.blocksPractice(u))fail(409,"An exam is live. Finish it before practicing.");}
 public void authorizeAnswer(User u)throws Exception{policy.require(u,"student");if(exams.blocksPractice(u))fail(409,"An exam is live.");}
 public List<Map<String,Object>> begin(User u,Practice b)throws Exception{
  authorizeBegin(u);
  if(!bank.containsSection(b.section()))fail(400,"Choose a section");if(!bank.levels().contains(b.difficulty())||!integer(b.size())||!List.of(10L,20L,50L,100L,200L).contains(n(b.size())))fail(400,"Choose a valid level and session size");
  List<Question> qs=questions.practice(u.id(),b.section(),b.difficulty(),n(b.size()));runs.saveRun(u.id(),new Run(new HashSet<>(qs.stream().map(Question::id).toList()),new HashSet<>(),now()+7200000));return qs.stream().map(ApiMapper::strip).toList();
 }
 public Map<String,Object> answer(User u,Answer b)throws Exception{
  authorizeAnswer(u);Run run=authorizedQuestion(u,str(b.id()));Question q=questions.find(b.id());
  if(q==null||!integer(b.choice())||n(b.choice())<0||n(b.choice())>3)fail(400,"Invalid answer");boolean correct=n(b.choice())==q.answer();
  practice.record(u.id(),q.id(),correct);run.submitted().add(q.id());runs.saveRun(u.id(),run);return obj("correct",correct,"answer",q.answer(),"explanation",q.explanation());
 }
 private Run authorizedQuestion(User u,String id)throws Exception{Run r=runs.run(u.id());if(r==null||r.expires()<now()||!r.ids().contains(id))fail(409,"Start a practice session first");if(r.submitted().contains(id))fail(409,"Question already submitted");return r;}
 private static final String[][] HINTS={
{"Apply the percentage as a multiplier to the original amount.","Successive percentages use a new base after each change.","Track the remaining fraction at each step before combining."},
{"Express price as a factor of cost.","Apply markdown to the marked price before comparing with cost.","Include extra expenses in effective cost before computing profit."},
{"Find the total number of ratio parts first.","Track the unchanged quantity while the mixture changes.","Scale both ratios until their shared term matches."},
{"Multiply the mean by the number of items to find the total.","Use weighted sums rather than averaging the averages.","Adjust the original total for the removed and replacement values."},
{"Convert each time to work done per unit time.","Add or subtract individual rates from the combined rate.","Treat work undone as a negative rate."},
{"Use distance divided by time.","Compute total distance and total time separately.","Convert units first and account for relative motion and lengths."},
{"Use principal, rate and elapsed time.","Apply the growth factor for each compounding period.","Calculate the balance at each transaction before accruing more interest."},
{"Use division with remainder.","Reduce the intermediate values modulo the divisor.","Look for repeating modular powers or patterns."},
{"Compare differences between neighboring terms.","Compare the changes in consecutive differences.","Check alternating operations separately."},
{"Map letters to alphabet positions and wrap around.","Check the effect of reversing the sequence before shifting.","Compare odd and even positions separately."},
{"Track north/south and east/west separately.","Represent movement on perpendicular axes.","Keep a running heading as turns change direction."},
{"Translate letters into numbered alphabet positions.","Compare step sizes between terms.","Check alternating subsequences for their own rules."},
{"Draw circles representing the sets and their inclusion.","Follow the chain of logical implications.","Test whether the conclusion must hold, not merely may hold."},
{"Compare all options for one common pattern.","Check whether each number shares the same property.","Look for a structural relation rather than just size."},
{"Extract the relevant rows and calculate the needed total.","Compare change against the original value, not the final value.","Compare ratios using the correct weighted denominator."},
{"Count favorable outcomes and all equally likely outcomes.","Update the denominator after a draw without replacement.","Break the event into disjoint cases before summing."},
{"Decide whether ordering matters before counting.","Multiply independent choices and avoid counting duplicates.","Split the requirement into mutually exclusive cases."},
{"Sketch slots and mark relative positions.","Translate each statement into a positional constraint.","Place fixed anchors first, then test remaining slots."},
{"Represent each statement as a set relation.","Check whether sets must overlap or be disjoint.","Follow inclusion chains; don't assume their converses."},
{"Draw a small family tree.","Trace one relationship at a time in the requested direction.","Separate generations and track each named relation."}
 };
 public Map<String,Object> hint(User u,String id)throws Exception{authorizeAnswer(u);authorizedQuestion(u,id);Question q=questions.find(id);if(q==null)fail(404,"Question not found");int topic=Integer.parseInt(q.section().substring(1))-1;int level=switch(str(q.data().get("difficulty"))){case "Easy"->0;case "Hard"->2;default->1;};return obj("hint",topic>=0&&topic<HINTS.length?HINTS[topic][level]:"Identify the given conditions and work through them one at a time.");}
 public List<Map<String,Object>> progress(User u)throws Exception{return practice.progress(u.id());}
}