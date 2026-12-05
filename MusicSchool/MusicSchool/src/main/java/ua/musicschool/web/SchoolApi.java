package ua.musicschool.web;
import ua.musicschool.service.SchoolService;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.http.HttpStatus;
import java.util.*;
@RestController @RequestMapping("/api")
public class SchoolApi {
 private final SchoolService service;
 public SchoolApi(SchoolService service){this.service=service;}
 @GetMapping("/auth/token") Map<String,String> token(CsrfToken token){return Map.of("token",token.getToken(),"headerName",token.getHeaderName());}
 @GetMapping("/auth/me") Map<String,Object> me(){return service.me();}
 @GetMapping("/meta") Map<String,Object> meta(){return service.metadata();}
 @GetMapping("/references") Map<String,Object> refs(){return service.references();}
 @GetMapping("/overview") Map<String,Object> overview(){return service.overview();}
 @GetMapping("/reports") Map<String,Object> reports(){return service.reports();}
 @GetMapping("/{resource}") List<Map<String,Object>> list(@PathVariable String resource,@RequestParam Map<String,String> filters){return service.list(resource,filters);}
 @GetMapping("/{resource}/{id}") Map<String,Object> detail(@PathVariable String resource,@PathVariable long id){return service.detail(resource,id);}
 @PostMapping("/{resource}") @ResponseStatus(HttpStatus.CREATED) Map<String,Object> create(@PathVariable String resource,@RequestBody Map<String,Object> body){return service.save(resource,null,body);}
 @RequestMapping(value="/{resource}/{id}",method={RequestMethod.PUT,RequestMethod.PATCH}) Map<String,Object> update(@PathVariable String resource,@PathVariable long id,@RequestBody Map<String,Object> body){return service.save(resource,id,body);}
 @DeleteMapping("/{resource}/{id}") Map<String,Object> remove(@PathVariable String resource,@PathVariable long id){return service.remove(resource,id);}
 @PostMapping("/lessons/{id}/status") Map<String,Object> lessonStatus(@PathVariable long id,@RequestBody Map<String,String> body){return service.lessonStatus(id,body.get("status"));}
 @GetMapping("/lessons/{id}/attendance") Map<String,Object> attendance(@PathVariable long id){return service.attendance(id);}
 @PutMapping("/lessons/{id}/attendance") Map<String,Object> attendance(@PathVariable long id,@RequestBody List<Map<String,Object>> body){return service.mark(id,body);}
 @PostMapping("/payments/{id}/status") Map<String,Object> paymentStatus(@PathVariable long id,@RequestBody Map<String,String> body){return service.paymentStatus(id,body.get("status"));}
 @PostMapping("/loans/{id}/return") Map<String,Object> returned(@PathVariable long id,@RequestBody Map<String,Object> body){return service.returnInstrument(id,body);}
}
