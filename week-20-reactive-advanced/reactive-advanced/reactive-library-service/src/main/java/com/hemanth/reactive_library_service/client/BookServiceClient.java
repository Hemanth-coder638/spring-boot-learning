package com.hemanth.reactive_library_service.client;

import com.hemanth.reactive_library_service.dto.BookResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class BookServiceClient {
    private WebClient bookServiceWebClient;

    public BookServiceClient(@Qualifier("bookServiceWebClient") WebClient bookServiceWebClient){
        this.bookServiceWebClient=bookServiceWebClient;
    }

    //Fetching one book from the existing BookService
    public Mono<BookResponse> getBookById(Long id){
        return bookServiceWebClient
                .get()
                .uri("/api/v1/books/{id}",id)
                .retrieve()
                .bodyToMono(BookResponse.class);
    }
}
