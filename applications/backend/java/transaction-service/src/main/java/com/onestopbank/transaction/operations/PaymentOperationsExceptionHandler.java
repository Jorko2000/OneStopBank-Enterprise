package com.onestopbank.transaction.operations;
import org.springframework.http.*;import org.springframework.web.bind.annotation.*;import java.util.Map;import java.util.NoSuchElementException;
@RestControllerAdvice
public class PaymentOperationsExceptionHandler {
 @ExceptionHandler(NoSuchElementException.class) ResponseEntity<?> notFound(Exception e){return ResponseEntity.status(404).body(Map.of("code","NOT_FOUND","message",e.getMessage()));}
 @ExceptionHandler(IllegalStateException.class) ResponseEntity<?> conflict(Exception e){return ResponseEntity.status(409).body(Map.of("code","INVALID_STATE","message",e.getMessage()));}
}
