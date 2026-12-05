package ua.musicschool.config;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Locale;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.filter.OncePerRequestFilter;
@Configuration
public class SecuritySetup {
 @Bean PasswordEncoder encoder(){return new BCryptPasswordEncoder();}
 @Bean UserDetailsService users(JdbcTemplate db){return name->{
  var rows=db.queryForList("SELECT u.*,t.status AS teacher_status FROM users u LEFT JOIN teachers t USING(teacher_id) WHERE username=?",name);
  if(rows.isEmpty())throw new UsernameNotFoundException("Невідомий користувач");var u=rows.getFirst();
  return User.withUsername(name).password(u.get("password_hash").toString()).roles(u.get("role").toString().toUpperCase(Locale.ROOT)).disabled(!Boolean.TRUE.equals(u.get("is_active"))||u.get("role").equals("Teacher")&&!"Active".equals(u.get("teacher_status"))).build();
 };}
 @Bean SecurityFilterChain filter(HttpSecurity http,JdbcTemplate db)throws Exception{
  http.authorizeHttpRequests(a->a.requestMatchers("/","/index.html","/app.js","/style.css","/favicon.svg","/api/auth/token","/actuator/health","/error").permitAll().requestMatchers("/api/**").authenticated().anyRequest().denyAll())
   .formLogin(f->f.loginProcessingUrl("/api/auth/login").successHandler((q,s,a)->json(s,200,"Вітаємо в школі")).failureHandler((q,s,e)->json(s,401,"Перевірте логін, пароль і доступ до системи")).permitAll())
   .logout(l->l.logoutUrl("/api/auth/logout").logoutSuccessHandler((q,s,a)->json(s,200,"Сесію завершено")))
   .exceptionHandling(e->e.authenticationEntryPoint((q,s,x)->json(s,401,"Увійдіть до системи")).accessDeniedHandler((q,s,x)->json(s,403,"Дія недоступна або форму потрібно оновити")))
   .addFilterBefore(new OncePerRequestFilter(){
    @Override protected void doFilterInternal(HttpServletRequest q,HttpServletResponse s,FilterChain chain)throws ServletException,IOException{
     var a=SecurityContextHolder.getContext().getAuthentication();
     if(a!=null&&a.isAuthenticated()&&!(a instanceof org.springframework.security.authentication.AnonymousAuthenticationToken)){
      var rows=db.queryForList("SELECT u.role,u.teacher_id,u.is_active,t.status FROM users u LEFT JOIN teachers t USING(teacher_id) WHERE username=?",a.getName());
      boolean valid=!rows.isEmpty()&&Boolean.TRUE.equals(rows.getFirst().get("is_active"))&&(!rows.getFirst().get("role").equals("Teacher")||"Active".equals(rows.getFirst().get("status")))&&a.getAuthorities().stream().anyMatch(x->x.getAuthority().equals("ROLE_"+rows.getFirst().get("role").toString().toUpperCase(Locale.ROOT)));
      if(!valid){SecurityContextHolder.clearContext();var session=q.getSession(false);if(session!=null)session.invalidate();json(s,401,"Доступ змінився. Увійдіть повторно");return;}
     }chain.doFilter(q,s);
    }
   },UsernamePasswordAuthenticationFilter.class);
  return http.build();
 }
 private static void json(HttpServletResponse s,int code,String message)throws IOException{s.setStatus(code);s.setContentType("application/json;charset=UTF-8");s.getWriter().write("{\"message\":\""+message+"\"}");}
}
