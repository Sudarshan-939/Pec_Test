package com.skillsprint.college.util;
import com.skillsprint.college.exception.ApiException;
import java.util.*;
public final class Values {
 private Values(){}
 public static Map<String,Object> obj(Object... a){Map<String,Object> m=new LinkedHashMap<>();for(int i=0;i<a.length;i+=2)m.put((String)a[i],a[i+1]);return m;}
 public static String str(Object x){return x==null?"":String.valueOf(x);}
 public static String clean(Object x,int len){String s=str(x).trim();return s.substring(0,Math.min(len,s.length()));}
 public static String clean(Object x){return clean(x,100);}
 public static long n(Object x){return ((Number)x).longValue();}
 public static Long nullableLong(Object x){return x==null?null:n(x);}
 public static Integer nullableInt(Object x){return x==null?null:((Number)x).intValue();}
 public static boolean same(Object a,Object b){return Objects.equals(a,b);}
 public static boolean integer(Object x){return x instanceof Number a&&Double.isFinite(a.doubleValue())&&a.doubleValue()==a.longValue();}
 public static Object numeric(Object x){if(x instanceof Number)return x;try{return Double.valueOf(str(x));}catch(Exception e){return null;}}
 public static long now(){return System.currentTimeMillis();}
 public static void fail(int code,String message){throw new ApiException(code,message);}
}