package com.skillsprint.college.entity;
import java.util.*;
import static com.skillsprint.college.util.Values.*;
public record Exam(String id,String title,String section,String dept,String cohort,String owner,long start,long finish,List<String> ids,boolean cameraEnabled){
 public Exam(String id,String title,String section,String dept,String cohort,String owner,long start,long finish,List<String> ids){this(id,title,section,dept,cohort,owner,start,finish,ids,false);}
 public static Exam from(Map<String,Object> r,List<String> ids){return new Exam(str(r.get("id")),str(r.get("title")),str(r.get("section")),str(r.get("dept")),str(r.get("cohort")),str(r.get("owner")),n(r.get("start")),n(r.get("finish")),List.copyOf(ids),r.get("camera_enabled")!=null&&n(r.get("camera_enabled"))==1);}
}