package com.hemanth.reactive_book_service_with_r2dbc.service;

import com.hemanth.reactive_book_service_with_r2dbc.client.AuthorServiceClient;
import com.hemanth.reactive_book_service_with_r2dbc.dto.BookRequest;
import com.hemanth.reactive_book_service_with_r2dbc.dto.BookResponse;
import com.hemanth.reactive_book_service_with_r2dbc.entity.Book;
import com.hemanth.reactive_book_service_with_r2dbc.exception.BookNotFoundException;
import com.hemanth.reactive_book_service_with_r2dbc.exception.DuplicateBookException;
import com.hemanth.reactive_book_service_with_r2dbc.repository.BookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
@RequiredArgsConstructor
public class BookService {
   private final BookRepository bookRepository;
   private final AuthorServiceClient authorServiceClient;
   //Getting all books with optional author filter
    public Flux<BookResponse> getAllBooks(String author){
        Flux<Book> books;
        if(author==null||author.isBlank()){
            books=bookRepository.findAll();
        }else{
            books=bookRepository.findByAuthorIgnoreCase(author.trim());
        }
        return books.flatMap(this::mapToResponse);
    }
    //Getting book By id
    public Mono<BookResponse> getBookById(Long id){
        return bookRepository.findById(id).switchIfEmpty(Mono.error(new BookNotFoundException(id)))
                .flatMap(this::mapToResponse);
    }
    //Creating book with duplicate title validation
    public Mono<BookResponse> createBook(BookRequest request){
        String title=request.getTitle().trim();
        Book book=new Book();
        book.setTitle(title);
        book.setAuthor(request.getAuthor().trim());
        book.setPrice(request.getPrice());
        return bookRepository.existsByTitleIgnoreCase(title).flatMap(exists->{
            if(exists){
                return Mono.error(new DuplicateBookException(title));
            }
            return bookRepository.save(book);
        }).onErrorMap(DuplicateKeyException.class,exception->new DuplicateBookException(title))
                .flatMap(this::mapToResponse);
    }
    //Updating book
    public Mono<BookResponse> updateBook(Long id,BookRequest request){
        return bookRepository.findById(id).switchIfEmpty(Mono.error(new BookNotFoundException(id)))
                .flatMap(existingBook->{
                    existingBook.setTitle(request.getTitle().trim());
                    existingBook.setAuthor(request.getAuthor().trim());
                    existingBook.setPrice(request.getPrice());
                    return bookRepository.save(existingBook);
                }).flatMap(this::mapToResponse);
    }
    //Deleting book
    public Mono<Void> deleteBook(Long id){
        return bookRepository.findById(id).switchIfEmpty(Mono.error(new BookNotFoundException(id)))
                .flatMap(bookRepository::delete);
    }
    //Finding books within a price range
    public Flux<BookResponse> getBooksByPriceRange(BigDecimal minPrice,BigDecimal maxPrice){
        return bookRepository.findBooksByPriceRange(minPrice,maxPrice)
                .flatMap(this::mapToResponse);
    }

    //Converting Book entity into BookResponse DTO
    private Mono<BookResponse> mapToResponse(Book book){
        return authorServiceClient.getAuthorDetails(book.getAuthor())
                .map(authorDetails -> new BookResponse(book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getPrice(),
                        book.getAvailable(),
                        authorDetails));
    }
}
