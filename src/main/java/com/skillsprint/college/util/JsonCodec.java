package com.skillsprint.college.util;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import java.io.*;
import java.util.*;
import static com.skillsprint.college.util.Values.*;
@Component public class JsonCodec {
 private final ObjectMapper json;
 private static final TypeReference<Map<String,Object>> MAP=new TypeReference<>(){};
 private static final TypeReference<List<String>> STRINGS=new TypeReference<>(){};
 public JsonCodec(ObjectMapper json){this.json=json;}
 public String encode(Object v)throws IOException{return json.writeValueAsString(v);}
 public Map<String,Object> map(String v)throws IOException{return json.readValue(v,MAP);}
 public Map<String,Object> map(InputStream v)throws IOException{return json.readValue(v,MAP);}
 public List<String> strings(String v)throws IOException{return json.readValue(v,STRINGS);}
 public Map<String,Object> body(HttpServletRequest r)throws Exception{
  byte[] bytes=r.getInputStream().readNBytes(100001);if(bytes.length>100000)fail(413,"Request too large");
  try{Map<String,Object> out=bytes.length==0?obj():json.readValue(bytes,MAP);if(out==null)fail(400,"Invalid JSON");return out;}catch(Exception e){fail(400,"Invalid JSON");return null;}
 }
}