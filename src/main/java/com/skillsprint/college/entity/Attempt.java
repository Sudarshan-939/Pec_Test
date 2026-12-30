package com.skillsprint.college.entity;
import java.util.*;
import static com.skillsprint.college.util.Values.*;
public record Attempt(String exam,String userId,Map<String,Object> answers,long started,Long submitted,Integer score){
 public static Attempt from(Map<String,Object> r,Map<String,Object> answers){return new Attempt(str(r.get("exam")),str(r.get("user_id")),answers,n(r.get("started")),nullableLong(r.get("submitted")),nullableInt(r.get("score")));}
 public boolean completed(){return submitted!=null;}
}