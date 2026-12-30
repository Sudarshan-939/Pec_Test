package com.skillsprint.college.dto;
import java.util.*;
import static com.skillsprint.college.util.Values.*;
/** Transport DTOs preserve input types until business validation. */
public final class Requests {
 private Requests(){}
 public record Login(String id,String password){public static Login of(Map<String,Object> b){return new Login(clean(b.get("id")).toUpperCase(Locale.ROOT),str(b.get("password")));}}
 public record Answer(Object id,Object choice){public static Answer of(Map<String,Object>b){return new Answer(b.get("id"),b.get("choice"));}}
 public record Practice(Object section,Object difficulty,Object size){public static Practice of(Map<String,Object>b){return new Practice(b.get("section"),b.get("difficulty")==null?"Easy":b.get("difficulty"),numeric(b.get("size")==null?10:b.get("size")));}}
 public record CreateExam(String title,Object section,Object count,Object duration,String cohort,Object difficulty,boolean cameraEnabled){public static CreateExam of(Map<String,Object>b){Object d=b.get("difficulty");return new CreateExam(clean(b.get("title")),b.get("section"),numeric(b.get("count")),numeric(b.get("duration")),clean(b.get("cohort")),d==null||str(d).isEmpty()?"Mixed":d,Boolean.TRUE.equals(b.get("cameraEnabled")));}}
 public record CreateQuestion(Object section,String prompt,List<String> options,Object answer,String explanation){public static CreateQuestion of(Map<String,Object>b){return new CreateQuestion(b.get("section"),clean(b.get("prompt"),500),b.get("options") instanceof List<?> list?list.stream().map(x->clean(x,150)).toList():List.of(),b.get("answer"),clean(b.get("explanation"),500));}}
 public record Enroll(String id,String name,String role,String dept,String cohort,String password){public static Enroll of(Map<String,Object>b){return new Enroll(clean(b.get("id")).toUpperCase(Locale.ROOT),clean(b.get("name")),str(b.get("role")),clean(b.get("dept")),clean(b.get("cohort")),str(b.get("password")));}}
}