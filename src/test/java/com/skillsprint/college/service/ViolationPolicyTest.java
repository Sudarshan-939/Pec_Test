package com.skillsprint.college.service;
import org.junit.jupiter.api.Test;import static org.junit.jupiter.api.Assertions.*;
class ViolationPolicyTest{
 @Test void threeWarningsThenFourthStopsOnlyDistinctPersistentEpisodes(){
  var s=ViolationPolicy.initial();long t=100000;
  for(int i=1;i<=4;i++){
   for(int j=0;j<5;j++){var tr=ViolationPolicy.sample(s,i%2==0?"phone_visible":"face_outside",t+=1250);s=tr.state();if(j<4)assertEquals(i-1,s.warnings());}
   assertEquals(i,s.warnings());assertEquals(i==4,s.cancelled());
   if(i<4){for(int j=0;j<8;j++)s=ViolationPolicy.sample(s,"face_missing",t+=1250).state();assertEquals(i,s.warnings(),"Continuous changed categories must not double count");
   for(int j=0;j<4;j++)s=ViolationPolicy.sample(s,"clear",t+=1250).state();assertFalse(s.latched());}
  }
  assertEquals(4,ViolationPolicy.sample(s,"clear",t+100000).state().warnings());
 }
 @Test void transientLowQualityAndGapsCannotCancel(){
  var s=ViolationPolicy.initial();long t=100000;
  s=ViolationPolicy.sample(s,"face_missing",t).state();s=ViolationPolicy.sample(s,"clear",t+1250).state();assertEquals(0,s.warnings());
  for(int i=0;i<20;i++)s=ViolationPolicy.sample(s,"face_outside",t+=10000).state();assertEquals(0,s.warnings());
  for(int i=0;i<20;i++)s=ViolationPolicy.sample(s,"unavailable",t+=1250).state();assertEquals(0,s.warnings());assertTrue(s.needsReview());assertFalse(s.cancelled());
 }
 @Test void fastRepeatedRequestsAndCooldownAreIgnored(){
  var s=ViolationPolicy.initial();long t=100000;s=ViolationPolicy.sample(s,"phone_visible",t).state();
  for(int i=0;i<100;i++)s=ViolationPolicy.sample(s,"phone_visible",t+10).state();assertEquals(1,s.samples());
  for(int i=1;i<=4;i++)s=ViolationPolicy.sample(s,"phone_visible",t+i*1250).state();assertEquals(1,s.warnings());
  for(int i=1;i<=3;i++)s=ViolationPolicy.sample(s,"clear",t+5000+i*1250).state();assertFalse(s.latched());
  s=ViolationPolicy.sample(s,"face_missing",t+9000).state();s=ViolationPolicy.sample(s,"face_missing",t+10250).state();assertEquals(1,s.warnings());
 }
}