package com.hemanth.reactive_library_service.handler;

import com.hemanth.reactive_library_service.dto.BookResponse;
import com.hemanth.reactive_library_service.service.LibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

import java.util.Map;

import static org.springframework.http.HttpStatus.BAD_REQUEST;

@Component
@RequiredArgsConstructor
public class BookHandler {
    private final LibraryService libraryService;

    //Borrowing a book
    public Mono<ServerResponse> borrowBook(ServerRequest request){
        Mono<Long> bookIdMono= parseId(request.pathVariable("id")
                ,"Invalid book ID");
        Mono<Long> userIdMono= getUserId(request);
        return Mono.zip(bookIdMono,userIdMono).
                flatMap(ids->libraryService.borrowBook(ids.getT1(),ids.getT2())
                ).flatMap(borrowRecord -> ServerResponse.status(HttpStatus.CREATED)
                        .bodyValue(borrowRecord)
                );
    }
    //Returning a book
    public Mono<ServerResponse> returnBook(ServerRequest request){
        Mono<Long> bookIdMono= parseId(request.pathVariable("id")
                ,"Invalid book ID");
        Mono<Long> userIdMono=getUserId(request);
        return Mono.zip(bookIdMono,userIdMono)
                .flatMap(ids->libraryService.returnBook(ids.getT1(),ids.getT2()))
                        .then(ServerResponse.ok().bodyValue(Map.of("message"
                                ,"Book returned successfully")));
    }
    //Streaming all available books using SSE
    public Mono<ServerResponse> streamAvailableBooks(ServerRequest request){
        return ServerResponse.ok().contentType(MediaType.TEXT_EVENT_STREAM)
                .body(libraryService.streamAvailableBooks(), BookResponse.class);
    }
    //Getting book profile with author details
    public Mono<ServerResponse>getBookProfile(ServerRequest request){
        return parseId(request.pathVariable("id"),
                "Invalid book ID")
                .flatMap(bookId->libraryService.getBookProfile(bookId))
                .flatMap(bookProfile->ServerResponse.ok().bodyValue(bookProfile));
    }
    //Getting user ID from query parameter
    private Mono<Long> getUserId(ServerRequest request){
        return Mono.justOrEmpty(request.queryParam("userId"))
                .switchIfEmpty(Mono.error(new ResponseStatusException(BAD_REQUEST,"userId query parameter is required")))
                .flatMap(value-> parseId(value,"Invalid user ID"));
    }
    //Validating numeric IDs
    private Mono<Long> parseId(String value,String errorMessage){
        return Mono.fromCallable(()->Long.valueOf(value))
                .onErrorMap(NumberFormatException.class
                        ,exception->new ResponseStatusException(BAD_REQUEST,errorMessage))
                .filter(id->id>0)
                .switchIfEmpty(Mono.error(new ResponseStatusException(BAD_REQUEST,errorMessage)));
    }
}
