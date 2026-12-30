package com.skillsprint.college.service;
import com.skillsprint.college.entity.*;
import com.skillsprint.college.security.*;
import com.skillsprint.college.exception.ApiException;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
class SecurityServicesTest {
 @Test void hashesAreCompatibleAndDoNotAcceptWrongPassword(){PasswordService p=new PasswordService();String salt="unit-test-salt";String hash=p.hash("unit-test-password",salt);assertEquals(128,hash.length());assertTrue(p.matches("unit-test-password",salt,hash));assertFalse(p.matches("unit-test-password!",salt,hash));assertNotEquals(hash,p.hash("unit-test-password","alternate-salt"));assertEquals(64,p.randomHex(32).length());}
 @Test void scopePolicyKeepsDepartmentAndCohortBoundaries(){RolePolicy policy=new RolePolicy();Exam e=new Exam("exam","Test","s1","CSE","III-A","MENTOR01",0,100,List.of("q"));
  User cse=user("student","CSE","III-A"),otherGroup=user("student","CSE","III-B"),ece=user("student","ECE","III-A"),hod=user("hod","CSE","ALL"),principal=user("principal","ALL","ALL");
  assertTrue(policy.matches(e,cse));assertFalse(policy.matches(e,otherGroup));assertFalse(policy.matches(e,ece));assertTrue(policy.matches(e,hod));assertTrue(policy.matches(e,principal));assertTrue(policy.viewsStudent(cse,hod));assertFalse(policy.viewsStudent(ece,hod));assertTrue(policy.viewsStudent(ece,principal));assertEquals(403,assertThrows(ApiException.class,()->policy.require(cse,"principal")).status());
 }
 private User user(String role,String dept,String cohort){return new User("x","Test",role,dept,cohort,"","");}
}