package com.hemanth.reactive_book_service_with_r2dbc.repository;

import com.hemanth.reactive_book_service_with_r2dbc.entity.Book;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

public interface BookRepository extends ReactiveCrudRepository<Book,Long> {

    Flux<Book> findByAuthorIgnoreCase(String author);
    Mono<Boolean> existsByTitleIgnoreCase(String title);
    @Query("""
            SELECT * FROM books WHERE price BETWEEN :minPrice AND :maxPrice
            """)
    Flux<Book> findBooksByPriceRange(@Param("minPrice") BigDecimal minPrice
            ,@Param("maxPrice") BigDecimal maxPrice);

}
