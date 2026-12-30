package com.skillsprint.college.entity;
import java.util.*;
import static com.skillsprint.college.util.Values.*;
public record User(String id,String name,String role,String dept,String cohort,String salt,String hash){
 public static User from(Map<String,Object> r){return r==null?null:new User(str(r.get("id")),str(r.get("name")),str(r.get("role")),str(r.get("dept")),str(r.get("cohort")),str(r.get("salt")),str(r.get("hash")));}
 public boolean hasRole(String... roles){return List.of(roles).contains(role);}
}