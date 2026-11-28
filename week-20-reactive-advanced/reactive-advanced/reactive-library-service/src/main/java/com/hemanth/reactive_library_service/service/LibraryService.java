package com.hemanth.reactive_library_service.service;

import com.hemanth.reactive_library_service.client.AuthorServiceClient;
import com.hemanth.reactive_library_service.client.UserServiceClient;
import com.hemanth.reactive_library_service.dto.AuthorDetails;
import com.hemanth.reactive_library_service.dto.BookProfileResponse;
import com.hemanth.reactive_library_service.dto.BookResponse;
import com.hemanth.reactive_library_service.entity.BorrowRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.reactive.TransactionalOperator;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class LibraryService {

    private final DatabaseClient databaseClient;
    private final TransactionalOperator transactionalOperator;
    private final UserServiceClient userServiceClient;
    private final AuthorServiceClient authorServiceClient;

    // Borrowing a book after validating the user
    public Mono<BorrowRecord> borrowBook(Long bookId, Long userId) {

        return userServiceClient.validateUser(userId)
                //Starting database borrowing operation after user validationg
                .then(Mono.defer(()->{
                    Mono<BorrowRecord> borrowOperation=databaseClient.sql("""
                            UPDATE books SET available= FALSE,
                            updated_at=CURRENT_TIMESTAMP WHERE id=:bookId AND
                            available=TRUE RETURNING id""")
                            .bind("bookId",bookId)
                            .map((row,metadata)->row.get("id",Long.class))
                            .one()
                            .flatMap(updatedBookId->databaseClient.sql("""
                                    INSERT INTO borrow_records(book_id,user_id,borrowed_at)
                                    VALUES(:bookId,:userId,CURRENT_TIMESTAMP) RETURNING *""")
                                    .bind("bookId",updatedBookId)
                                    .bind("userId",userId)
                                    .map((row,metadata)->BorrowRecord.builder()
                                            .id(row.get("id",Long.class))
                                            .bookId(row.get("book_id",Long.class))
                                            .userId(row.get("user_id",Long.class))
                                            .borrowedAt(row.get("borrowed_at",java.time.LocalDateTime.class))
                                            .build()
                                    )
                                    .one()
                            )
                            .switchIfEmpty(Mono.defer(()->checkBookAvailabilityFailure(bookId)));
                    //Both database operations executing in one transaction
                    return borrowOperation.as(transactionalOperator::transactional);
                }));
    }

    // Returning a borrowed book
    public Mono<Void> returnBook(Long bookId, Long userId) {

        Mono<Long> findActiveBorrowing = databaseClient.sql("""
                        UPDATE borrow_records
                        SET returned_at = CURRENT_TIMESTAMP
                        WHERE book_id = :bookId
                          AND user_id = :userId
                          AND returned_at IS NULL
                        RETURNING book_id
                        """)
                .bind("bookId", bookId)
                .bind("userId", userId)
                .map((row, metadata) -> row.get("book_id", Long.class))
                .one()
                .switchIfEmpty(Mono.defer(() ->
                        checkReturnFailure(bookId)
                ));

        Mono<Void> returnOperation = findActiveBorrowing
                .flatMap(returnedBookId ->
                        databaseClient.sql("""
                                UPDATE books
                                SET available = TRUE,
                                    updated_at = CURRENT_TIMESTAMP
                                WHERE id = :bookId
                                """)
                                .bind("bookId", returnedBookId)
                                .fetch()
                                .rowsUpdated()
                                .flatMap(rowsUpdated -> {

                                    if (rowsUpdated == 1) {
                                        return Mono.<Void>empty();
                                    }

                                    return Mono.error(
                                            new IllegalStateException(
                                                    "Book availability update failed"
                                            )
                                    );
                                })
                );

        // Both return operations executing in one transaction.
        return returnOperation.as(transactionalOperator::transactional);
    }

    //Fetching book details and combining them with author details
    public Mono<BookProfileResponse> getBookProfile(Long bookId){
        //Fetching book details from postgresql
        Mono<BookResponse> bookMono=databaseClient.sql("""
                SELECT id,title,author,price,available
                FROM books WHERE  id=:bookId""")
                .bind("bookId",bookId)
                .map((row,metadata)->BookResponse.builder()
                        .id(row.get("id",Long.class))
                        .title(row.get("title",String.class))
                        .author(row.get("author",String.class))
                        .price(row.get("price",BigDecimal.class))
                        .available(row.get("available",Boolean.class))
                        .build())
                .one()
                .switchIfEmpty(Mono.error(new ResponseStatusException(HttpStatus.NOT_FOUND
                        ,"Book not found")));
        //Fetching author details and combine both responses
        return bookMono.flatMap(book->{
            Mono<AuthorDetails> authorMono=authorServiceClient.getAuthorDetails(book.getAuthor());
            return Mono.zip(Mono.just(book),authorMono
                    ,(bookResponse,authorDetails)->
                    BookProfileResponse.builder().book(bookResponse)
                            .authorDetails(authorDetails)
                            .build());
        });
    }
    //Streaming all currently available books
    public Flux<BookResponse> streamAvailableBooks(){
        return databaseClient.sql("""
                SELECT id,title,author,price,available FROM books 
                WHERE available = TRUE ORDER BY id""")
                .map((row,metadata)->BookResponse.builder()
                        .id(row.get("id",Long.class))
                        .title(row.get("title",String.class))
                        .author(row.get("author",String.class))
                        .price(row.get("price", BigDecimal.class))
                        .available(row.get("available",Boolean.class))
                        .build()).all();
    }


    // Distinguishing between a missing book and an unavailable book.
    private Mono<BorrowRecord> checkBookAvailabilityFailure(Long bookId) {

        return databaseClient.sql("""
                        SELECT id FROM books WHERE id = :bookId
                        """)
                .bind("bookId", bookId)
                .map((row, metadata) -> row.get("id", Long.class))
                .one()
                .flatMap(id -> Mono.<BorrowRecord>error(
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Book is not available"
                        )
                ))
                .switchIfEmpty(Mono.<BorrowRecord>error(
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Book not found"
                        )
                ));
    }

    // Distinguishing between a missing book and no active borrowing record.
    private Mono<Long> checkReturnFailure(Long bookId) {

        return databaseClient.sql("""
                        SELECT id FROM books WHERE id = :bookId
                        """)
                .bind("bookId", bookId)
                .map((row, metadata) -> row.get("id", Long.class))
                .one()
                .flatMap(id -> Mono.<Long>error(
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "No active borrowing record found for this user"
                        )
                ))
                .switchIfEmpty(Mono.<Long>error(
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Book not found"
                        )
                ));
    }
}