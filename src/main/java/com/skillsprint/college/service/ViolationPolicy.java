package com.skillsprint.college.service;
import java.util.Set;
/** Server-clock policy. No image, identity or biometric features enter this state. */
public final class ViolationPolicy {
 public static final Set<String> TYPES=Set.of("clear","calibrating","unavailable","face_missing","face_outside","phone_visible");
 public record State(String category,long since,long lastSeen,int samples,boolean latched,long clearSince,int warnings,long lastWarning,boolean cancelled,boolean needsReview){}
 public record Transition(State state,String event){}
 public static State initial(){return new State("",0,0,0,false,0,0,0,false,false);}
 public static Transition sample(State s,String type,long now){
  if(s.cancelled())return new Transition(s,null);
  if(s.lastSeen()>0&&now-s.lastSeen()<650)return new Transition(s,null);
  boolean gap=s.lastSeen()==0||now-s.lastSeen()>3500, changed=!type.equals(s.category());
  boolean technical=type.equals("unavailable")||type.equals("calibrating");
  boolean clear=type.equals("clear");long since=gap||changed?now:s.since();int samples=gap||changed?1:s.samples()+1;
  long clearSince=clear?(gap||changed?now:s.clearSince()):0;
  boolean latched=s.latched(),review=s.needsReview();int warnings=s.warnings();long last=s.lastWarning();String event=null;boolean cancelled=false;
  if(type.equals("unavailable")&&!review){review=true;event="technical_review";}
  if(clear&&now-clearSince>=2500&&samples>=3)latched=false;
  if(!clear&&!technical&&!latched&&samples>=4&&now-since>=4500&&(last==0||now-last>=10000)){
   warnings++;last=now;latched=true;event=type;cancelled=warnings>=4;if(cancelled)review=true;
  }
  return new Transition(new State(type,since,now,samples,latched,clearSince,warnings,last,cancelled,review),event);
 }
 private ViolationPolicy(){}
}