package com.skillsprint.college.entity;
import java.util.*;
import static com.skillsprint.college.util.Values.*;
public record Attempt(String exam,String userId,Map<String,Object> answers,long started,Long submitted,Integer score,boolean cancelled,int warnings,boolean needsReview){
 public Attempt(String exam,String userId,Map<String,Object> answers,long started,Long submitted,Integer score){this(exam,userId,answers,started,submitted,score,false,0,false);}
 public static Attempt from(Map<String,Object> r,Map<String,Object> answers){return new Attempt(str(r.get("exam")),str(r.get("user_id")),answers,n(r.get("started")),nullableLong(r.get("submitted")),nullableInt(r.get("score")),r.get("cancelled")!=null&&n(r.get("cancelled"))==1,r.get("warning_count")==null?0:(int)n(r.get("warning_count")),r.get("needs_review")!=null&&n(r.get("needs_review"))==1);}
 public boolean completed(){return submitted!=null;}
}