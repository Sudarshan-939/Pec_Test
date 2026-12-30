package com.skillsprint.college.entity;
import java.util.*;
import static com.skillsprint.college.util.Values.*;
public record Question(Map<String,Object> data){
 public String id(){return str(data.get("id"));}
 public String section(){return str(data.get("section"));}
 public int answer(){return ((Number)data.get("answer")).intValue();}
 public Object explanation(){return data.get("explanation");}
}