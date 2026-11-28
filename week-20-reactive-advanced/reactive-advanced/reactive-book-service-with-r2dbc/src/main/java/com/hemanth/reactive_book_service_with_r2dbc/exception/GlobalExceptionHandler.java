package com.hemanth.reactive_book_service_with_r2dbc.exception;

import com.hemanth.reactive_book_service_with_r2dbc.dto.ApiError;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {
    //Handling book not found
    @ExceptionHandler(BookNotFoundException.class)
    public ResponseEntity<ApiError> handleBookNotFound(BookNotFoundException exception){
        ApiError error=new ApiError(Instant.now(),404,"Not Found", exception.getMessage(), Map.of());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(error);
    }
    //Handling validation errors
    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ApiError> handleValidationErrors(WebExchangeBindException exception){
        Map<String,String> fieldErrors=new LinkedHashMap<>();
        exception.getFieldErrors().forEach(error->fieldErrors.putIfAbsent(error.getField(),error.getDefaultMessage()));
        ApiError error=new ApiError(Instant.now(),400,"Bad Request","Validation failed",fieldErrors);
        return ResponseEntity.badRequest().body(error);
    }
    //Handling duplicate book
    @ExceptionHandler(DuplicateBookException.class)
    public ResponseEntity<ApiError> handleDuplicateBook(DuplicateBookException exception){
        ApiError error=new ApiError(Instant.now(),
                409,
                "Conflict",
                exception.getMessage(),
                Map.of());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

}
