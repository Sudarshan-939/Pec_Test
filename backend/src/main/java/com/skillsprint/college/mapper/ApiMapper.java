package com.skillsprint.college.mapper;
import com.skillsprint.college.dto.PublicUserDto;
import com.skillsprint.college.entity.*;
import java.util.*;
import static com.skillsprint.college.util.Values.*;
public final class ApiMapper {
 private ApiMapper(){}
 public static PublicUserDto publicUser(User u){return new PublicUserDto(u.id(),u.name(),u.role(),u.dept(),u.cohort());}
 public static Map<String,Object> student(User u){return obj("id",u.id(),"name",u.name(),"dept",u.dept(),"cohort",u.cohort());}
 public static Map<String,Object> strip(Question q){Map<String,Object> out=new LinkedHashMap<>(q.data());out.remove("answer");out.remove("explanation");return out;}
 public static Map<String,Object> exam(Exam e){return obj("id",e.id(),"title",e.title(),"section",e.section(),"dept",e.dept(),"cohort",e.cohort(),"owner",e.owner(),"start",e.start(),"finish",e.finish(),"total",e.ids().size(),"cameraEnabled",e.cameraEnabled());}
 public static Map<String,Object> submitted(Exam e,Attempt a){return obj("submitted",true,"score",a.score(),"total",e.ids().size());}
}