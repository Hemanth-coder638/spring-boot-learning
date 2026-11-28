package com.hemanth.reactive_library_service.router;

import com.hemanth.reactive_library_service.handler.BookHandler;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
@RequiredArgsConstructor
public class BookRouter {
    private final BookHandler bookHandler;
    @Bean
    public RouterFunction<ServerResponse> bookRoutes(){
        return route()
                //Borrowing a book
                .POST("/api/v1/books/{id}/borrow",bookHandler::borrowBook)
                //Returning a book
                .POST("/api/v1/books/{id}/return",bookHandler::returnBook)
                //Streaming available books using SSE
                .GET("/api/v1/books/stream",bookHandler::streamAvailableBooks)
                //Getting book profile with author details
                .GET("/api/v1/books/{id}/profile",bookHandler::getBookProfile)
                //Handling application errors
                .onError(ResponseStatusException.class
                        ,(exception,request)->
                                ServerResponse.status(exception.getStatusCode())
                                .bodyValue(Map.of("message",exception.getReason()!= null
                                        ?exception.getReason():"Request failed"))
                )
                //Handling unexpected errors
                .onError(Exception.class,(
                        (exception, request) ->
                                ServerResponse.status(HttpStatus.INTERNAL_SERVER_ERROR)
                                .bodyValue(Map.of("message","Internal server error")))
                ).build();
    }
}

