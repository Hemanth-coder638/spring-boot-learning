package com.hemanth.reactive_book_service_with_r2dbc.controller;

import com.hemanth.reactive_book_service_with_r2dbc.dto.BookRequest;
import com.hemanth.reactive_book_service_with_r2dbc.dto.BookResponse;
import com.hemanth.reactive_book_service_with_r2dbc.service.BookService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/v1/books")
@RequiredArgsConstructor
public class BookController {
    private final BookService bookService;
    //GET all books with optional author filter
    @GetMapping
    public Flux<BookResponse> getAllBooks(@RequestParam(required = false)String author){
        return bookService.getAllBooks(author);
    }
    //GET book by ID
    @GetMapping("/{id}")
    public Mono<BookResponse> getBookById(@PathVariable Long id){
        return bookService.getBookById(id);
    }
    //POST creating book
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<BookResponse> createBook(@Valid @RequestBody Mono<BookRequest> request){
        return request.flatMap(bookService::createBook);
    }
    //PUT updating book
    @PutMapping("{id}")
    public Mono<BookResponse> updateBook(@PathVariable Long id,@Valid @RequestBody Mono<BookRequest> request){
        return request.flatMap(bookRequest->bookService.updateBook(id,bookRequest));
    }
    //GET book by filtering with price range
    @GetMapping("/price-range")
    public Flux<BookResponse> getBooksByPriceRange(@RequestParam BigDecimal minPrice,@RequestParam BigDecimal maxPrice){
        return bookService.getBooksByPriceRange(minPrice,maxPrice);
    }
    //DELETE book
    @DeleteMapping("{id}")
    public Mono<ResponseEntity<Void>> deleteBook(@PathVariable Long id){
        return bookService.deleteBook(id).thenReturn(ResponseEntity.noContent().build());
    }
    //Streaming all books using Server-Sent Events
    @GetMapping(value="/stream/books",produces= MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<BookResponse>> streamBooks(){
        return bookService.getAllBooks(null)
                .map(book->ServerSentEvent.<BookResponse>builder()
                        .id(String.valueOf(book.getId())).event("book").data(book).build());
    }
    
}
