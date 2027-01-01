package com.skillsprint.college.security;
import org.bouncycastle.crypto.generators.SCrypt;import org.springframework.stereotype.Component;import java.nio.charset.StandardCharsets;import java.security.*;import java.util.HexFormat;
@Component public class PasswordService {
 // SHA-256 denylist fingerprint of the retired, previously public local demo fixture.
 // Not a user credential or a stored account hash. Never use this value for authentication.
 private static final byte[] RETIRED_DEMO_FINGERPRINT=HexFormat.of().parseHex("ffb1b29ce2d3abdc65af1d79fac500124dc20adc24f3916f3ad8be2bb8f8a9f4");
 public static boolean isRetiredDemoPassword(String candidate){
  if(candidate==null||candidate.length()>300)return false;
  try{return MessageDigest.isEqual(RETIRED_DEMO_FINGERPRINT,MessageDigest.getInstance("SHA-256").digest(candidate.getBytes(StandardCharsets.UTF_8)));}
  catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
 }
 private final SecureRandom random=new SecureRandom();
 public String randomHex(int size){byte[] b=new byte[size];random.nextBytes(b);return HexFormat.of().formatHex(b);}
 public byte[] derive(String password,String salt){return SCrypt.generate(password.getBytes(StandardCharsets.UTF_8),salt.getBytes(StandardCharsets.UTF_8),16384,8,1,64);}
 public String hash(String password,String salt){return HexFormat.of().formatHex(derive(password,salt));}
 public boolean matches(String password,String salt,String stored){return MessageDigest.isEqual(derive(password,salt),HexFormat.of().parseHex(stored));}
}