package com.skillsprint.college.entity;
import java.util.*;import static com.skillsprint.college.util.Values.*;
/** Pending student request; credentials never included in API mappings. */
public record Registration(String id,String name,String dept,String cohort,String salt,String hash,long requested,String status,String reviewer,Long reviewed){
 public static Registration from(Map<String,Object> r){return r==null?null:new Registration(str(r.get("id")),str(r.get("name")),str(r.get("dept")),str(r.get("cohort")),str(r.get("salt")),str(r.get("hash")),n(r.get("requested")),str(r.get("status")),r.get("reviewer")==null?null:str(r.get("reviewer")),nullableLong(r.get("reviewed")));}
}