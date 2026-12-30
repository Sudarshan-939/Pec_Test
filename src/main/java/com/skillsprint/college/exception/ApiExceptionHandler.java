package com.skillsprint.college.exception;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import static com.skillsprint.college.util.Values.*;
@RestControllerAdvice(basePackages="com.skillsprint.college.controller") public class ApiExceptionHandler {
 @ExceptionHandler(ApiException.class) public ResponseEntity<Object> expected(ApiException e){return ResponseEntity.status(e.status()).contentType(MediaType.APPLICATION_JSON).body(obj("error",e.getMessage()));}
 @ExceptionHandler(Exception.class) public ResponseEntity<Object> unexpected(Exception e){System.err.println("API request failed: "+e.getClass().getSimpleName());return ResponseEntity.internalServerError().contentType(MediaType.APPLICATION_JSON).body(obj("error","Server error"));}
}