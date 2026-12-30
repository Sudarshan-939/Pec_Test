package com.skillsprint.college.security;
import com.skillsprint.college.entity.User;import com.skillsprint.college.exception.ApiException;import com.skillsprint.college.repository.SqliteStore;import com.skillsprint.college.util.JsonCodec;
import jakarta.servlet.*;import jakarta.servlet.http.*;import org.springframework.core.Ordered;import org.springframework.core.annotation.Order;import org.springframework.stereotype.Component;import org.springframework.web.filter.OncePerRequestFilter;
import java.io.*;import java.net.URI;import java.util.Objects;
import static com.skillsprint.college.util.Values.*;
@Component @Order(Ordered.HIGHEST_PRECEDENCE) public class SessionFilter extends OncePerRequestFilter {
 private static final String USER=SessionFilter.class.getName()+".user";
 private final SqliteStore db;private final SessionService sessions;private final JsonCodec json;
 public SessionFilter(SqliteStore db,SessionService sessions,JsonCodec json){this.db=db;this.sessions=sessions;this.json=json;}
 public static User user(HttpServletRequest request){return (User)request.getAttribute(USER);}
 @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain)throws ServletException,IOException{
  res.setHeader("Permissions-Policy","camera=(self), microphone=()");res.setHeader("Cache-Control","no-store");res.setHeader("X-Content-Type-Options","nosniff");res.setHeader("Content-Security-Policy","default-src 'self'; style-src 'self'; script-src 'self' 'wasm-unsafe-eval'; img-src 'self' data:; frame-ancestors 'none'");
  if(!req.getRequestURI().startsWith("/api/")){chain.doFilter(req,res);return;}
  synchronized(db.lock()){
   try{String origin=req.getHeader("Origin");boolean post="POST".equals(req.getMethod());if(post&&origin!=null){try{if(!Objects.equals(URI.create(origin).getAuthority(),req.getHeader("Host")))fail(403,"Origin not allowed");}catch(IllegalArgumentException e){fail(403,"Origin not allowed");}}
    boolean publicRoute=(post&&(req.getRequestURI().equals("/api/login")||req.getRequestURI().equals("/api/register")))||("GET".equals(req.getMethod())&&req.getRequestURI().equals("/api/registration-options"));if(!publicRoute){User u=sessions.authenticate(req);if(u==null)fail(401,"Please sign in");req.setAttribute(USER,u);}
   }catch(ApiException e){writeError(res,e.status(),e.getMessage());return;}catch(Exception e){writeError(res,500,"Server error");return;}
   chain.doFilter(req,res);
  }
 }
 private void writeError(HttpServletResponse r,int status,String msg)throws IOException{r.setStatus(status);r.setContentType("application/json");r.getWriter().write(json.encode(obj("error",msg)));}
}