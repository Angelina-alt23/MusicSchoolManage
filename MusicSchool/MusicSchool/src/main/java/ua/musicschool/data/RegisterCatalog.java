package ua.musicschool.data;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.*;
@Component
public class RegisterCatalog {
 public record Field(String name,String label,String kind,boolean required,int length,Integer precision,Integer scale,String ref,List<String> options,Object initial,boolean readonly){}
 public record Register(String table,String pk,String title,List<String> columns,List<Field> fields){
  public String selection(){return pk+","+String.join(",",fields.stream().filter(f->!f.kind().equals("password")).map(Field::name).toList());}
 }
 public final Map<String,Register> entries;
 public RegisterCatalog(ObjectMapper mapper)throws Exception{try(var in=new ClassPathResource("catalog.json").getInputStream()){entries=mapper.readValue(in,new TypeReference<LinkedHashMap<String,Register>>(){});}}
 public Register get(String key){var result=entries.get(key);if(result==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Розділ не знайдено");return result;}
}
