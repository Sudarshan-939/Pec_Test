package com.skillsprint.college.security;
import com.skillsprint.college.config.AppSettings;
import com.skillsprint.college.dto.Requests.Login;
import com.skillsprint.college.entity.User;
import com.skillsprint.college.entity.Registration;
import com.skillsprint.college.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import java.util.*;import java.util.regex.*;
import static com.skillsprint.college.util.Values.*;
/** Retains the existing opaque HttpOnly cookie and SQLite session table. No JWT impersonation or token migration. */
@Service public class SessionService {
 private static final Pattern COOKIE=Pattern.compile("(?:^|;\\s*)session=([a-f0-9]+)");private static final long DAY=86400000L;
 
 public record LoginResult(User user,String token){}
 private final RuntimeRepository rates;
 private final RegistrationRepository registrations;private final UserRepository users;private final SessionRepository sessions;private final PasswordService passwords;private final AppSettings settings;
 public SessionService(UserRepository users,SessionRepository sessions,PasswordService passwords,AppSettings settings,RegistrationRepository registrations,RuntimeRepository rates){this.rates=rates;this.registrations=registrations;this.users=users;this.sessions=sessions;this.passwords=passwords;this.settings=settings;}
 public String token(HttpServletRequest req){Matcher m=COOKIE.matcher(Objects.toString(req.getHeader("Cookie"),""));return m.find()?m.group(1):null;}
 public User authenticate(HttpServletRequest req)throws Exception{return sessions.authenticated(token(req),now());}
 public LoginResult login(Login input,String remote)throws Exception{
  String key=remote+"|"+input.id();long t=now();rates.rate("login",key,8,60000,"Try again in one minute");if(settings.hosted())rates.rate("login-origin",remote,70,60000,"Too many requests. Try again shortly.");
  if(settings.hosted()&&PasswordService.isRetiredDemoPassword(input.password()))fail(401,"Incorrect ID or password");
  User u=users.find(input.id());if(u==null&&input.password().length()<=300){Registration reg=registrations.find(input.id());if(reg!=null&&same(reg.status(),"Pending")&&passwords.matches(input.password(),reg.salt(),reg.hash()))fail(403,"Your student account is pending staff approval.");}if(u==null||input.password().length()>300||!passwords.matches(input.password(),u.salt(),u.hash()))fail(401,"Incorrect ID or password");
  rates.clearRate("login",key);String tok=passwords.randomHex(32);sessions.create(tok,u.id(),t+DAY);return new LoginResult(u,tok);
 }
 public void logout(HttpServletRequest req)throws Exception{sessions.revoke(token(req));}
 public String cookie(String token,boolean expire){return "session="+token+"; HttpOnly; SameSite=Strict; Path=/; Max-Age="+(expire?0:86400)+(settings.production()?"; Secure":"");}
}