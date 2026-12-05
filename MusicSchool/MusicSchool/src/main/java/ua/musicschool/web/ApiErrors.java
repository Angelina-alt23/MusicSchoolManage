package ua.musicschool.web;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.*;
import org.springframework.http.converter.HttpMessageNotReadableException;
import java.util.Map;
@RestControllerAdvice
public class ApiErrors {
 @ExceptionHandler(ResponseStatusException.class) ResponseEntity<?> status(ResponseStatusException e){return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",e.getReason()==null?"Дію не виконано":e.getReason()));}
 @ExceptionHandler(DataIntegrityViolationException.class) ResponseEntity<?> integrity(Exception e){return ResponseEntity.status(409).body(Map.of("message","Запис уже існує або використовується в історії. Перевірте унікальність, допустимі значення та зв’язки."));}
 @ExceptionHandler(PessimisticLockingFailureException.class) ResponseEntity<?> locked(Exception e){return ResponseEntity.status(409).body(Map.of("message","Дані зараз змінюються. Оновіть сторінку й повторіть дію."));}
 @ExceptionHandler({IllegalArgumentException.class,ArithmeticException.class,java.time.DateTimeException.class,HttpMessageNotReadableException.class,org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class}) ResponseEntity<?> format(Exception e){return ResponseEntity.badRequest().body(Map.of("message","Перевірте формат дат, часу, кількостей і сум."));}
}
