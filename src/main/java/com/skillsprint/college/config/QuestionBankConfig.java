package com.skillsprint.college.config;
import com.skillsprint.college.entity.Question;
import com.skillsprint.college.util.JsonCodec;
import org.springframework.stereotype.Component;
import java.util.*;
import java.io.*;
@Component public class QuestionBankConfig {
 private final List<Map<String,Object>> sections;private final List<String> levels;private final List<Question> bank;
 @SuppressWarnings("unchecked") public QuestionBankConfig(JsonCodec json)throws IOException {
  try(InputStream in=getClass().getResourceAsStream("/question-bank.json")){Map<String,Object> book=json.map(in);sections=List.copyOf((List<Map<String,Object>>)book.get("sections"));levels=List.copyOf((List<String>)book.get("levels"));bank=((List<Map<String,Object>>)book.get("bank")).stream().map(Question::new).toList();}
 }
 public List<Map<String,Object>> sections(){return sections;}
 public List<String> levels(){return levels;}
 public List<Question> bank(){return bank;}
 public boolean containsSection(Object id){return sections.stream().anyMatch(s->Objects.equals(s.get("id"),id));}
}