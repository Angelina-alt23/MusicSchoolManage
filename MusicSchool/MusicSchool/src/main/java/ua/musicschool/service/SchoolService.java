package ua.musicschool.service;

import java.math.*;
import java.sql.*;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ua.musicschool.data.*;
import ua.musicschool.data.RegisterCatalog.*;

@Service
public class SchoolService {
 private final SchoolStore store;
 private final RegisterCatalog catalog;
 private final PasswordEncoder encoder;
 public SchoolService(SchoolStore store,RegisterCatalog catalog,PasswordEncoder encoder){this.store=store;this.catalog=catalog;this.encoder=encoder;}
 private void require(boolean condition,String message){if(!condition)throw new ResponseStatusException(HttpStatus.CONFLICT,message);}
 private void deny(){throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Ця дія недоступна для вашої ролі");}
 private long number(Object value){if(value==null)throw new IllegalArgumentException();return new BigDecimal(value.toString()).longValueExact();}
 private LocalDate date(Object value){if(value==null)throw new IllegalArgumentException();return value instanceof java.sql.Date d?d.toLocalDate():LocalDate.parse(value.toString());}
 private LocalTime time(Object value){if(value==null)throw new IllegalArgumentException();return value instanceof java.sql.Time t?t.toLocalTime():LocalTime.parse(value.toString());}
 private boolean same(Object a,Object b){return Objects.equals(a==null?null:a.toString(),b==null?null:b.toString());}
 public Map<String,Object> me(){return store.one("SELECT u.user_id,u.username,u.role,u.teacher_id,t.first_name,t.last_name FROM users u LEFT JOIN teachers t USING(teacher_id) WHERE username=? AND u.is_active",SecurityContextHolder.getContext().getAuthentication().getName());}
 private boolean admin(){return me().get("role").equals("Admin");}
 private long teacher(){return number(me().get("teacher_id"));}
 private void access(String resource,boolean write){catalog.get(resource);if(admin())return;if(!write&&Set.of("students","teachers","courses","groups","enrollments","rooms","lessons").contains(resource))return;deny();}
 private String scope(String resource,List<Object> args){
  if(admin())return "";long id=teacher();
  var clause=switch(resource){
   case "students"->"student_id IN (SELECT e.student_id FROM enrollments e JOIN study_groups g USING(group_id) WHERE g.teacher_id=?)";
   case "teachers"->"teacher_id=?";
   case "groups"->"teacher_id=?";
   case "enrollments","lessons"->"group_id IN (SELECT group_id FROM study_groups WHERE teacher_id=?)";
   default->null;
  };if(clause==null)return "";args.add(id);return " AND "+clause;
 }
 private Map<String,Object> sanitize(String resource,Map<String,Object> row){if(!admin()&&resource.equals("enrollments"))row.remove("agreed_monthly_fee");return row;}
 public Map<String,Object> metadata(){var result=new LinkedHashMap<String,Object>();for(var entry:catalog.entries.entrySet())try{access(entry.getKey(),false);result.put(entry.getKey(),entry.getValue());}catch(ResponseStatusException ignored){}return result;}
 public Map<String,Object> references(){
  var result=new LinkedHashMap<String,Object>();
  for(var resource:List.of("students","teachers","courses","groups","enrollments","rooms","instruments")){
   try{access(resource,false);}catch(ResponseStatusException e){continue;}
   var r=catalog.get(resource);var args=new ArrayList<Object>();String label=switch(resource){case "students","teachers"->"last_name||' '||first_name";case "courses"->"course_name";case "groups"->"group_name";case "rooms"->"room_name";case "instruments"->"inventory_code||' · '||instrument_name";case "enrollments"->"(SELECT last_name||' '||first_name FROM students WHERE students.student_id=enrollments.student_id)||' · '||(SELECT group_name FROM study_groups WHERE study_groups.group_id=enrollments.group_id)";default->r.pk();};
   result.put(resource,store.jdbc().queryForList("SELECT "+r.pk()+" AS id,"+label+" AS label FROM "+r.table()+" WHERE 1=1"+scope(resource,args)+" ORDER BY label",args.toArray()));
  }return result;
 }
 private Object convert(Field f,Object value){
  if(value==null||value instanceof String s&&s.isBlank()){require(!f.required(),"Заповніть поле «"+f.label()+"»");return null;}
  return switch(f.kind()){
   case "integer","ref"->{long n=number(value);require(n>=Integer.MIN_VALUE&&n<=Integer.MAX_VALUE,"Завелике число");yield (int)n;}
   case "decimal"->{var n=new BigDecimal(value.toString()).setScale(f.scale(),RoundingMode.UNNECESSARY);require(n.precision()<=f.precision(),"Завелика сума");yield n;}
   case "date"->java.sql.Date.valueOf(date(value));
   case "time"->java.sql.Time.valueOf(time(value));
   case "boolean"->{if(!(value instanceof Boolean))throw new IllegalArgumentException();yield value;}
   case "select"->{require(f.options().contains(value.toString()),"Оберіть допустиме значення стану");yield value.toString();}
   default->{var s=value.toString().strip();require(f.length()==0||s.length()<=f.length(),"Скоротіть поле «"+f.label()+"»");yield s;}
  };
 }
 private Map<String,Object> values(Register r,Map<String,Object> body,boolean create){
  var out=new LinkedHashMap<String,Object>();
  for(var key:body.keySet())require(r.fields().stream().anyMatch(f->f.name().equals(key)&&!f.readonly()),"Невідоме або недоступне поле: "+key);
  for(var f:r.fields())if(!f.readonly()){
   if(body.containsKey(f.name()))out.put(f.name(),convert(f,body.get(f.name())));
   else if(create&&f.initial()!=null)out.put(f.name(),convert(f,f.initial()));
   else if(create&&f.required())require(false,"Заповніть поле «"+f.label()+"»");
  }return out;
 }
 public List<Map<String,Object>> list(String resource,Map<String,String> filters){
  access(resource,false);var r=catalog.get(resource);var args=new ArrayList<Object>();var where=new StringBuilder(" WHERE 1=1");where.append(scope(resource,args));
  var q=filters.get("q");if(q!=null&&!q.isBlank()){
   var names=r.fields().stream().filter(f->f.kind().equals("text")||f.kind().equals("textarea")).map(Field::name).toList();
   if(!names.isEmpty()){where.append(" AND (").append(String.join(" OR ",names.stream().map(n->n+" ILIKE ?").toList())).append(")");for(var ignored:names)args.add("%"+q+"%");}
  }
  for(var f:r.fields())if(filters.containsKey(f.name())&&!filters.get(f.name()).isBlank()&&!Set.of("password","textarea","text").contains(f.kind())){
   Object v=filters.get(f.name());if(f.kind().equals("boolean")){if(!List.of("true","false").contains(v.toString()))throw new IllegalArgumentException();v=Boolean.valueOf(v.toString());}where.append(" AND ").append(f.name()).append("=?");args.add(convert(f,v));
  }
  if(resource.equals("lessons")&&filters.containsKey("teacher_id")){where.append(" AND group_id IN (SELECT group_id FROM study_groups WHERE teacher_id=?)");args.add(number(filters.get("teacher_id")));}
  String dateColumn=switch(resource){case "lessons"->"lesson_date";case "payments"->"payment_date";case "loans"->"issue_date";default->null;};
  if(dateColumn!=null){if(filters.containsKey("from")&&!filters.get("from").isBlank()){where.append(" AND ").append(dateColumn).append(">=?");args.add(java.sql.Date.valueOf(filters.get("from")));}if(filters.containsKey("to")&&!filters.get("to").isBlank()){where.append(" AND ").append(dateColumn).append("<=?");args.add(java.sql.Date.valueOf(filters.get("to")));}}
  var sort=filters.getOrDefault("sort",resource.equals("lessons")?"lesson_date":r.pk());require(sort.equals(r.pk())||r.fields().stream().anyMatch(f->f.name().equals(sort)&&!f.kind().equals("password")),"Недоступне сортування");
  var dir=filters.getOrDefault("direction",resource.equals("lessons")?"asc":"desc");require(List.of("asc","desc").contains(dir),"Оберіть напрямок сортування");
  return store.jdbc().queryForList("SELECT "+r.selection()+" FROM "+r.table()+where+" ORDER BY "+sort+" "+dir+(resource.equals("lessons")?",start_time":"")+" LIMIT 500",args.toArray()).stream().map(row->sanitize(resource,row)).toList();
 }
 public Map<String,Object> detail(String resource,long id){
  access(resource,false);var r=catalog.get(resource);var args=new ArrayList<Object>();args.add(id);var row=store.one("SELECT "+r.selection()+" FROM "+r.table()+" WHERE "+r.pk()+"=?"+scope(resource,args),args.toArray());sanitize(resource,row);
  if(resource.equals("students")){
   row.put("enrollments",list("enrollments",Map.of("student_id",String.valueOf(id))));
   if(admin()){row.put("payments",store.jdbc().queryForList("SELECT p.* FROM payments p JOIN enrollments e USING(enrollment_id) WHERE e.student_id=? ORDER BY payment_date DESC",id));row.put("loans",store.jdbc().queryForList("SELECT il.*,i.instrument_name FROM instrument_loans il JOIN instruments i USING(instrument_id) WHERE student_id=? ORDER BY issue_date DESC",id));}
  }
  if(resource.equals("groups"))row.put("roster",list("enrollments",Map.of("group_id",String.valueOf(id))));
  return row;
 }
 @Transactional public Map<String,Object> save(String resource,Long id,Map<String,Object> body){
  store.serialise();access(resource,true);var r=catalog.get(resource);var changed=values(r,body,id==null);var old=id==null?null:store.row(r,id);var merged=new LinkedHashMap<String,Object>();if(old!=null)merged.putAll(old);merged.putAll(changed);
  if(resource.equals("users")){
   var password=(String)changed.remove("password");require(id!=null||password!=null&&!password.isBlank(),"Для нового користувача задайте пароль");
   if(password!=null&&!password.isBlank()){require(password.length()>=8&&password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length<=72,"Пароль: від 8 символів і до 72 байтів");changed.put("password_hash",encoder.encode(password));}
   require(id==null||id!=number(me().get("user_id"))||Boolean.TRUE.equals(merged.get("is_active"))&&merged.get("role").equals("Admin"),"Не блокуйте власний адміністративний доступ");
   if(merged.get("role").equals("Teacher"))require(merged.get("teacher_id")!=null&&store.exists("SELECT count(*) FROM teachers WHERE teacher_id=? AND status='Active'",merged.get("teacher_id")),"Для викладача потрібен активний профіль педагога");
  }
  validate(resource,id,merged,old,changed);
  require(!changed.isEmpty(),"Немає змін для збереження");if(id==null)id=store.insert(r,changed);else store.update(r,id,changed);
  return detail(resource,id);
 }
 private void unchanged(Map<String,Object> row,Map<String,Object> old,String... fields){for(var f:fields)require(same(row.get(f),old.get(f)),"Поле «"+f+"» зафіксоване в історії");}
 private void validate(String resource,Long id,Map<String,Object> row,Map<String,Object> old,Map<String,Object> changed){
  long key=id==null?0:id;
  if(resource.equals("students")){
   require(row.get("birth_date")==null||!date(row.get("birth_date")).isAfter(LocalDate.now()),"Дата народження не може бути в майбутньому");
   require(!date(row.get("enrollment_date")).isAfter(LocalDate.now()),"Дата реєстрації не може бути в майбутньому");
   if(!row.get("status").equals("Active"))require(!store.exists("SELECT count(*) FROM enrollments WHERE student_id=? AND status='Active'",key),"Спочатку призупиніть або завершіть активні зарахування");
   if(old!=null&&!same(row.get("enrollment_date"),old.get("enrollment_date")))require(!store.exists("SELECT count(*) FROM enrollments WHERE student_id=? AND enrollment_date<?",key,row.get("enrollment_date")),"Зарахування не можуть передувати реєстрації учня");
  }
  if(resource.equals("teachers"))require(!date(row.get("hire_date")).isAfter(LocalDate.now()),"Дата прийняття не може бути в майбутньому");
  if(resource.equals("groups")){
   require(number(row.get("max_students"))>0,"Група повинна мати місця");require(!row.get("study_format").equals("Individual")||number(row.get("max_students"))==1,"Для індивідуального навчання доступне одне місце");
   require(row.get("end_date")==null||!date(row.get("end_date")).isBefore(date(row.get("start_date"))),"Завершення не може передувати початку");
   if(id==null||!same(row.get("teacher_id"),old.get("teacher_id")))require(store.exists("SELECT count(*) FROM teachers WHERE teacher_id=? AND status='Active'",row.get("teacher_id")),"Оберіть активного викладача");
   if(id==null||!same(row.get("course_id"),old.get("course_id")))require(store.exists("SELECT count(*) FROM courses WHERE course_id=? AND is_active",row.get("course_id")),"Програма неактивна");
   require(store.jdbc().queryForObject("SELECT count(*) FROM enrollments WHERE group_id=? AND status='Active'",Long.class,key)<=number(row.get("max_students")),"Нова місткість замала для зарахованих учнів");
   require(!store.exists("SELECT count(*) FROM lessons l JOIN classrooms c USING(classroom_id) WHERE l.group_id=? AND l.lesson_status='Planned' AND c.capacity<?",key,row.get("max_students")),"Місткість запланованої аудиторії замала");
   if(old!=null){
    if(store.exists("SELECT count(*) FROM lessons WHERE group_id=? AND lesson_status<>'Cancelled'",key))unchanged(row,old,"teacher_id","course_id");
    if(store.exists("SELECT count(*) FROM enrollments WHERE group_id=?",key))unchanged(row,old,"course_id");
    require(!store.exists("SELECT count(*) FROM lessons WHERE group_id=? AND lesson_status<>'Cancelled' AND (lesson_date<? OR (?::date IS NOT NULL AND lesson_date>?::date))",key,row.get("start_date"),row.get("end_date"),row.get("end_date")),"Дати групи мають охоплювати її заняття");
   }
   if(Set.of("Completed","Cancelled").contains(row.get("status")))require(!store.exists("SELECT count(*) FROM enrollments WHERE group_id=? AND status IN ('Active','Paused')",key)&&!store.exists("SELECT count(*) FROM lessons WHERE group_id=? AND lesson_status='Planned'",key),"Спочатку завершіть зарахування та заплановані уроки");
  }
  if(resource.equals("enrollments")){
   if(old!=null)unchanged(row,old,"student_id","group_id","enrollment_date");
   var student=store.one("SELECT * FROM students WHERE student_id=?",row.get("student_id"));var group=store.one("SELECT * FROM study_groups WHERE group_id=?",row.get("group_id"));
   require(!date(row.get("enrollment_date")).isAfter(LocalDate.now())&&!date(row.get("enrollment_date")).isBefore(date(student.get("enrollment_date"))),"Перевірте дату зарахування учня");
   if(row.get("status").equals("Active")){
    require(student.get("status").equals("Active"),"Учня призупинено або він завершив навчання");require(Set.of("Planned","Active").contains(group.get("status")),"Група вже завершена або скасована");
    require(store.exists("SELECT count(*) FROM courses WHERE course_id=? AND is_active",group.get("course_id")),"Програма неактивна");
    long count=store.jdbc().queryForObject("SELECT count(*) FROM enrollments WHERE group_id=? AND status='Active' AND enrollment_id<>?",Long.class,row.get("group_id"),key);require(count<number(group.get("max_students")),"У групі немає вільних місць");
    require(!store.exists("SELECT count(*) FROM lessons a JOIN lessons b ON a.lesson_date=b.lesson_date AND a.start_time<b.end_time AND b.start_time<a.end_time JOIN enrollments e ON e.group_id=b.group_id WHERE a.group_id=? AND b.group_id<>a.group_id AND e.student_id=? AND e.status='Active' AND a.lesson_status='Planned' AND b.lesson_status='Planned'",row.get("group_id"),row.get("student_id")),"Розклад групи перетинається з іншими заняттями учня");
   }
  }
  if(resource.equals("rooms")){
   if(!Boolean.TRUE.equals(row.get("is_available")))require(!store.exists("SELECT count(*) FROM lessons WHERE classroom_id=? AND lesson_status='Planned'",key),"Спочатку перенесіть заплановані уроки з аудиторії");
   require(!store.exists("SELECT count(*) FROM lessons l JOIN study_groups g USING(group_id) WHERE classroom_id=? AND lesson_status='Planned' AND max_students>?",key,row.get("capacity")),"Заплановані групи потребують більше місць");
  }
  if(resource.equals("lessons")){
   if(old==null)require(row.get("lesson_status").equals("Planned"),"Новий урок починається зі стану «Заплановано»");
   else {require(old.get("lesson_status").equals("Planned"),"Проведені або скасовані уроки не редагуються");require(row.get("lesson_status").equals("Planned"),"Змініть стан через дії картки уроку");}
   require(time(row.get("end_time")).isAfter(time(row.get("start_time"))),"Завершення уроку має бути після початку");
   var group=store.one("SELECT g.*,t.status AS teacher_status,c.is_active FROM study_groups g JOIN teachers t USING(teacher_id) JOIN courses c USING(course_id) WHERE group_id=?",row.get("group_id"));
   require(Set.of("Planned","Active").contains(group.get("status"))&&group.get("teacher_status").equals("Active")&&Boolean.TRUE.equals(group.get("is_active")),"Група, викладач і програма мають бути активними");
   require(!date(row.get("lesson_date")).isBefore(date(group.get("start_date")))&&(group.get("end_date")==null||!date(row.get("lesson_date")).isAfter(date(group.get("end_date")))),"Дата уроку поза межами навчання групи");
   var room=store.one("SELECT * FROM classrooms WHERE classroom_id=?",row.get("classroom_id"));require(Boolean.TRUE.equals(room.get("is_available")),"Аудиторія недоступна");require(number(room.get("capacity"))>=number(group.get("max_students")),"Аудиторія замала для групи");
   require(!store.exists("SELECT count(*) FROM lessons l JOIN study_groups g USING(group_id) WHERE l.lesson_id<>? AND l.lesson_date=? AND l.lesson_status<>'Cancelled' AND l.start_time<? AND l.end_time>? AND (l.classroom_id=? OR g.teacher_id=?)",key,row.get("lesson_date"),row.get("end_time"),row.get("start_time"),row.get("classroom_id"),group.get("teacher_id")),"Час перетинається з іншим уроком у викладача або аудиторії");
   require(!store.exists("SELECT count(*) FROM lessons l JOIN enrollments a ON a.group_id=l.group_id JOIN enrollments b ON b.student_id=a.student_id WHERE b.group_id=? AND a.status='Active' AND b.status='Active' AND l.lesson_id<>? AND l.lesson_date=? AND l.lesson_status<>'Cancelled' AND l.start_time<? AND l.end_time>?",row.get("group_id"),key,row.get("lesson_date"),row.get("end_time"),row.get("start_time")),"Учень цієї групи вже має урок у цей час");
  }
  if(resource.equals("payments")){
   if(old==null)require(row.get("payment_status").equals("Pending"),"Новий платіж спочатку очікує підтвердження");
   else {require(old.get("payment_status").equals("Pending"),"Підтверджені платежі не редагуються");require(row.get("payment_status").equals("Pending"),"Скористайтеся дією підтвердження або повернення");}
   var e=store.one("SELECT * FROM enrollments WHERE enrollment_id=?",row.get("enrollment_id"));
   require(date(row.get("billing_month")).getDayOfMonth()==1,"Вкажіть перше число розрахункового місяця");
   require(!date(row.get("payment_date")).isAfter(LocalDate.now()),"Дата оплати не може бути в майбутньому");
   require(!date(row.get("billing_month")).isBefore(date(e.get("enrollment_date")).withDayOfMonth(1)),"Місяць оплати передує зарахуванню");
  }
  if(resource.equals("instruments")&&Set.of("Repair","Retired").contains(row.get("condition_status")))require(!store.exists("SELECT count(*) FROM instrument_loans WHERE instrument_id=? AND return_date IS NULL",key),"Спочатку зареєструйте повернення інструмента");
  if(resource.equals("loans")){
   require(old==null,"Видачу не редагують; зареєструйте її повернення");
   require(store.exists("SELECT count(*) FROM instruments WHERE instrument_id=? AND condition_status IN ('Excellent','Good')",row.get("instrument_id")),"Інструмент у ремонті або списаний");
   require(store.exists("SELECT count(*) FROM students WHERE student_id=? AND status='Active'",row.get("student_id")),"Видача доступна лише активному учню");
   require(!date(row.get("issue_date")).isAfter(LocalDate.now())&&!date(row.get("due_date")).isBefore(date(row.get("issue_date"))),"Перевірте дати видачі й повернення");
   require(!store.exists("SELECT count(*) FROM instrument_loans WHERE instrument_id=? AND return_date IS NULL",row.get("instrument_id")),"Цей інструмент уже перебуває в користуванні");
  }
 }
 @Transactional public Map<String,Object> remove(String resource,long id){
  store.serialise();access(resource,true);var r=catalog.get(resource);store.row(r,id);
  require(!Set.of("enrollments","payments","loans","lessons").contains(resource),"Операційні записи зберігаються в історії. Змініть стан через картку");
  require(!resource.equals("users")||id!=number(me().get("user_id")),"Не можна видалити власний доступ");
  store.jdbc().update("DELETE FROM "+r.table()+" WHERE "+r.pk()+"=?",id);return Map.of("message","Запис видалено");
 }
 private Map<String,Object> lessonAccess(long id){return detail("lessons",id);}
 @Transactional public Map<String,Object> lessonStatus(long id,String next){
  store.serialise();var lesson=lessonAccess(id);require(lesson.get("lesson_status").equals("Planned"),"Стан уроку вже зафіксований");
  require(next!=null&&List.of("Completed","Cancelled").contains(next),"Недоступний стан уроку");if(!admin()&&!next.equals("Completed"))deny();
  if(next.equals("Completed"))require(!LocalDateTime.of(date(lesson.get("lesson_date")),time(lesson.get("end_time"))).isAfter(LocalDateTime.now()),"Завершити можна лише урок, час якого вже минув");
  store.jdbc().update("UPDATE lessons SET lesson_status=? WHERE lesson_id=?",next,id);return detail("lessons",id);
 }
 public Map<String,Object> attendance(long lessonId){
  var lesson=lessonAccess(lessonId);
  var rows=store.jdbc().queryForList("SELECT s.student_id,s.first_name,s.last_name,e.status AS enrollment_status,a.attendance_status,a.comment,a.marked_at FROM enrollments e JOIN students s USING(student_id) LEFT JOIN attendance a ON a.student_id=s.student_id AND a.lesson_id=? WHERE e.group_id=? AND e.enrollment_date<=? AND (e.status='Active' OR a.attendance_id IS NOT NULL) ORDER BY s.last_name,s.first_name",lessonId,lesson.get("group_id"),lesson.get("lesson_date"));
  return Map.of("lesson",lesson,"students",rows);
 }
 @Transactional public Map<String,Object> mark(long lessonId,List<Map<String,Object>> marks){
  store.serialise();var roster=attendance(lessonId);var lesson=(Map<?,?>)roster.get("lesson");require(lesson.get("lesson_status").equals("Completed"),"Присутність заповнюють після завершення уроку");
  var allowed=new HashSet<Long>();for(var row:(List<Map<String,Object>>)roster.get("students"))allowed.add(number(row.get("student_id")));
  require(marks!=null&&marks.size()<=500,"Забагато відміток");var seen=new HashSet<Long>();
  for(var mark:marks){require(mark.keySet().stream().allMatch(k->Set.of("student_id","attendance_status","comment").contains(k)),"Невідоме поле відвідування");long student=number(mark.get("student_id"));require(allowed.contains(student)&&seen.add(student),"Учень не належить до цього уроку або повторюється");
   var status=mark.get("attendance_status");require(status!=null&&Set.of("Present","Absent","Excused").contains(status.toString()),"Оберіть відмітку присутності");String comment=mark.get("comment")==null?null:mark.get("comment").toString();require(comment==null||comment.length()<=2000,"Скоротіть примітку");
   store.jdbc().update("INSERT INTO attendance(lesson_id,student_id,attendance_status,comment) VALUES(?,?,?,?) ON CONFLICT(lesson_id,student_id) DO UPDATE SET attendance_status=EXCLUDED.attendance_status,comment=EXCLUDED.comment,marked_at=CURRENT_TIMESTAMP",lessonId,student,status,comment);
  }return attendance(lessonId);
 }
 @Transactional public Map<String,Object> paymentStatus(long id,String next){
  store.serialise();access("payments",true);var p=store.row(catalog.get("payments"),id);
  require(next!=null&&(p.get("payment_status").equals("Pending")&&next.equals("Confirmed")||p.get("payment_status").equals("Confirmed")&&next.equals("Refunded")),"Недоступний перехід стану платежу");
  store.jdbc().update("UPDATE payments SET payment_status=? WHERE payment_id=?",next,id);return detail("payments",id);
 }
 @Transactional public Map<String,Object> returnInstrument(long id,Map<String,Object> body){
  store.serialise();access("loans",true);var loan=store.row(catalog.get("loans"),id);require(loan.get("return_date")==null,"Повернення вже зареєстровано");require(body.keySet().stream().allMatch(k->Set.of("return_date","condition_on_return","condition_status").contains(k)),"Невідоме поле повернення");
  var returned=date(body.get("return_date"));require(!returned.isBefore(date(loan.get("issue_date")))&&!returned.isAfter(LocalDate.now()),"Перевірте дату повернення");String condition=Objects.toString(body.get("condition_on_return"),"");require(condition.length()<=100,"Скоротіть опис стану");var status=Objects.toString(body.get("condition_status"),"");require(Set.of("Excellent","Good","Repair","Retired").contains(status),"Оберіть стан інструмента");
  store.jdbc().update("UPDATE instrument_loans SET return_date=?,condition_on_return=? WHERE loan_id=?",java.sql.Date.valueOf(returned),condition,id);store.jdbc().update("UPDATE instruments SET condition_status=? WHERE instrument_id=?",status,loan.get("instrument_id"));return detail("loans",id);
 }
 public Map<String,Object> overview(){
  
  var lessons=store.jdbc().queryForList("SELECT l.*,g.group_name,c.room_name,t.last_name||' '||t.first_name AS teacher_name FROM lessons l JOIN study_groups g USING(group_id) JOIN classrooms c USING(classroom_id) JOIN teachers t USING(teacher_id) WHERE l.lesson_date=CURRENT_DATE"+(admin()?"":" AND g.teacher_id=?")+" ORDER BY start_time",admin()?new Object[]{}:new Object[]{teacher()});
  var data=new LinkedHashMap<String,Object>();data.put("lessons",lessons);data.put("students",list("students",Map.of("status","Active")).size());data.put("groups",list("groups",Map.of("status","Active")).size());
  if(admin()){data.put("openLoans",store.jdbc().queryForObject("SELECT count(*) FROM instrument_loans WHERE return_date IS NULL",Long.class));data.put("income",store.jdbc().queryForObject("SELECT COALESCE(sum(amount),0) FROM payments WHERE payment_status='Confirmed' AND payment_date>=date_trunc('month',CURRENT_DATE)::date",BigDecimal.class));}
  return data;
 }
 public Map<String,Object> reports(){
  String teacherScope=admin()?"":" AND g.teacher_id=?";Object[] args=admin()?new Object[]{}:new Object[]{teacher()};
  var attendance=store.jdbc().queryForList("SELECT s.student_id,s.last_name,s.first_name,count(*) FILTER(WHERE a.attendance_status='Present') AS present_count,count(*) FILTER(WHERE a.attendance_status='Absent') AS absent_count,count(*) FILTER(WHERE a.attendance_status='Excused') AS excused_count FROM students s JOIN attendance a USING(student_id) JOIN lessons l USING(lesson_id) JOIN study_groups g USING(group_id) WHERE l.lesson_status='Completed'"+teacherScope+" GROUP BY s.student_id ORDER BY s.last_name,s.first_name",args);
  var workload=store.jdbc().queryForList("SELECT t.teacher_id,t.last_name||' '||t.first_name AS teacher,count(l.lesson_id) AS completed_lessons FROM teachers t LEFT JOIN study_groups g USING(teacher_id) LEFT JOIN lessons l ON l.group_id=g.group_id AND l.lesson_status='Completed'"+(admin()?"":" WHERE t.teacher_id=?")+" GROUP BY t.teacher_id ORDER BY completed_lessons DESC,teacher",args);
  var result=new LinkedHashMap<String,Object>();result.put("attendance",attendance);result.put("workload",workload);
  if(admin())result.put("income",store.jdbc().queryForList("SELECT c.course_name,count(p.payment_id) AS payments_count,sum(p.amount) AS confirmed_amount FROM payments p JOIN enrollments e USING(enrollment_id) JOIN study_groups g USING(group_id) JOIN courses c USING(course_id) WHERE p.payment_status='Confirmed' GROUP BY c.course_id ORDER BY confirmed_amount DESC"));return result;
 }
}
