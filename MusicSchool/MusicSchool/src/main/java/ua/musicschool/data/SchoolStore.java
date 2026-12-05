package ua.musicschool.data;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@Repository
public class SchoolStore {
 private final JdbcTemplate db;
 public SchoolStore(JdbcTemplate db){this.db=db;}
 public JdbcTemplate jdbc(){return db;}
 public Map<String,Object> one(String sql,Object... args){var rows=db.queryForList(sql,args);if(rows.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Запис не знайдено");return rows.getFirst();}
 public void serialise(){db.queryForList("SELECT pg_advisory_xact_lock(240112)");}
 public boolean exists(String sql,Object... args){return db.queryForObject(sql,Long.class,args)>0;}
 public Map<String,Object> row(RegisterCatalog.Register r,long id){return one("SELECT "+r.selection()+" FROM "+r.table()+" WHERE "+r.pk()+"=?",id);}
 public long insert(RegisterCatalog.Register r,Map<String,Object> fields){return db.queryForObject("INSERT INTO "+r.table()+" ("+String.join(",",fields.keySet())+") VALUES ("+String.join(",",Collections.nCopies(fields.size(),"?"))+") RETURNING "+r.pk(),Long.class,fields.values().toArray());}
 public void update(RegisterCatalog.Register r,long id,Map<String,Object> fields){var args=new ArrayList<>(fields.values());args.add(id);db.update("UPDATE "+r.table()+" SET "+String.join(",",fields.keySet().stream().map(k->k+"=?").toList())+" WHERE "+r.pk()+"=?",args.toArray());}
}
