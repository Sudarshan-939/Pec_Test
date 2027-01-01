package com.skillsprint.college.security;
import com.skillsprint.college.entity.*;import org.springframework.stereotype.Component;
import static com.skillsprint.college.util.Values.*;
@Component public class RolePolicy {
 public void require(User user,String... roles){if(user==null||!user.hasRole(roles))fail(403,"Access denied");}
 public boolean matches(Exam e,User u){return u.hasRole("principal")||(same(u.dept(),e.dept())&&(u.hasRole("hod")||same(e.cohort(),"ALL")||same(u.cohort(),e.cohort())));}
 public boolean managesRegistration(String dept,String cohort,User viewer){return viewer.hasRole("principal")||(same(dept,viewer.dept())&&(viewer.hasRole("hod")||(viewer.hasRole("mentor")&&same(cohort,viewer.cohort()))));}
 public boolean viewsStudent(User s,User viewer){return viewer.hasRole("principal")||(same(s.dept(),viewer.dept())&&(viewer.hasRole("hod")||same(s.cohort(),viewer.cohort())));}
}