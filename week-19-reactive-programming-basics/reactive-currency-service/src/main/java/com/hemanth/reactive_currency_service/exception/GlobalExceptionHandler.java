package com.hemanth.reactive_currency_service.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(CurrencyNotFoundException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleCurrencyNotFound(CurrencyNotFoundException ex){
        ErrorResponse error=new ErrorResponse(HttpStatus.BAD_REQUEST.value(),ex.getMessage(), LocalDateTime.now());
        return Mono.just(ResponseEntity.badRequest().body(error));
    }

    @ExceptionHandler(WebClientResponseException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleExternalApiError(WebClientResponseException ex){
        ErrorResponse error=new ErrorResponse(HttpStatus.BAD_GATEWAY.value(), "Currency provider is currently unavailable",LocalDateTime.now());
        return Mono.just(ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(error));
    }

    @ExceptionHandler(WebExchangeBindException.class)
    public Mono<ResponseEntity<ErrorResponse>> handleValidationError(WebExchangeBindException ex){
        String message=ex.getFieldErrors()
                .stream()
                .findFirst()
                .map(FieldError::getDefaultMessage)
                .orElse("Invalid Request");
        ErrorResponse error=new ErrorResponse(HttpStatus.BAD_REQUEST.value(),message,LocalDateTime.now());
        return Mono.just(ResponseEntity.badRequest().body(error));
    }

}
