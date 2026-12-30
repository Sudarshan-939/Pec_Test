package com.skillsprint.college.security;
import org.bouncycastle.crypto.generators.SCrypt;import org.springframework.stereotype.Component;import java.nio.charset.StandardCharsets;import java.security.*;import java.util.HexFormat;
@Component public class PasswordService {
 private final SecureRandom random=new SecureRandom();
 public String randomHex(int size){byte[] b=new byte[size];random.nextBytes(b);return HexFormat.of().formatHex(b);}
 public byte[] derive(String password,String salt){return SCrypt.generate(password.getBytes(StandardCharsets.UTF_8),salt.getBytes(StandardCharsets.UTF_8),16384,8,1,64);}
 public String hash(String password,String salt){return HexFormat.of().formatHex(derive(password,salt));}
 public boolean matches(String password,String salt,String stored){return MessageDigest.isEqual(derive(password,salt),HexFormat.of().parseHex(stored));}
}