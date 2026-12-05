package ua.musicschool.config;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
@Configuration
public class DemoAccess {
 @Bean ApplicationRunner passwords(JdbcTemplate db,PasswordEncoder encoder,Environment env){return args->{
  for(var entry:java.util.Map.of("admin","AdminMusic2026!","teacher","TeacherMusic2026!","teacher2","TeacherTwoMusic2026!").entrySet()){
   if(db.queryForObject("SELECT count(*) FROM users WHERE username=? AND password_hash='DEMO'",Integer.class,entry.getKey())>0)
    db.update("UPDATE users SET password_hash=? WHERE username=? AND password_hash='DEMO'",encoder.encode(env.getProperty(entry.getKey().toUpperCase(java.util.Locale.ROOT)+"_PASSWORD",entry.getValue())),entry.getKey());
  }
 };}
}
