package com.hemanth.reactive_book_service_without_r2dbc.service;

import com.hemanth.reactive_book_service_without_r2dbc.dto.BookRequest;
import com.hemanth.reactive_book_service_without_r2dbc.dto.BookResponse;
import com.hemanth.reactive_book_service_without_r2dbc.entity.Book;
import com.hemanth.reactive_book_service_without_r2dbc.exception.BookNotFoundException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class BookService {
    private final ConcurrentHashMap<Long, Book> books=new ConcurrentHashMap<>();
    private final AtomicLong idGenerator=new AtomicLong();

    //GET all books
    public Flux<BookResponse> getAllBooks(String author){
        return Flux.fromIterable(books.values())
                .filter(book->author==null||author.isBlank()
                        ||book.getAuthor().equalsIgnoreCase(author)).map(this::mapToResponse);
    }
    //GET book by ID
    public Mono<BookResponse> getBookById(Long id){
        return Mono.justOrEmpty(books.get(id)).switchIfEmpty(Mono.error(new BookNotFoundException(id)))
                .map(this::mapToResponse);
    }
    //CREATE book
    public Mono<BookResponse> createBook(BookRequest request){
        Long id =idGenerator.getAndIncrement();
        Book book=new Book(id,request.getTitle(),request.getAuthor(),request.getPrice());
        books.put(id,book);
        return Mono.just(mapToResponse(book));
    }
    //UPDATE book
    public Mono<BookResponse> updateBook(Long id,BookRequest request){
        return Mono.defer(()->{
            Book existingBook=books.get(id);
            if(existingBook==null){
                return Mono.error(new BookNotFoundException(id));
            }
            existingBook.setTitle(request.getTitle());
            existingBook.setAuthor(request.getAuthor());
            existingBook.setPrice(request.getPrice());
            return Mono.just(mapToResponse(existingBook));
        });
    }
    //DELETE book
    public Mono<Void> deleteBook(Long id){
        return Mono.defer(()->{
            Book removedBook=books.remove(id);
            if(removedBook==null){
                return Mono.error(new BookNotFoundException(id));
            }
            return Mono.empty();
        });
    }
    //Converting Book entity to response DTO
    private BookResponse mapToResponse(Book book){
        return new BookResponse(book.getId(),book.getTitle(),book.getAuthor(),book.getPrice());
    }
}
