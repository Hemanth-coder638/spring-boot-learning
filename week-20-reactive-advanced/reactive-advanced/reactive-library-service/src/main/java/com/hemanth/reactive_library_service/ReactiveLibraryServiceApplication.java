package com.hemanth.reactive_library_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ReactiveLibraryServiceApplication {
    /*Full Stack Reactive Project (Two Parts)
    Build a reactive service called LibraryService that combines everything from this
    module. This is a two-part problem. Part one is the foundation. Part two adds the
    reactive and resilience layer on top.
    Problem 5
    -------------------------------
    Build the complete backend for a Library that manages Book records and
    tracks BorrowRecord when a user borrows a book.
    Homework for Spring WebFlux 2
    Schema:
    books: id, title, author, price, available (boolean), created_at, updated_at
    borrow_records: id, book_id, user_id, borrowed_at, returned_at (nullable)
    Requirements:
    Full CRUD for Book using the functional router model with BookRouter and
            BookHandler
    POST /api/v1/books/{id}/borrow?userId= endpoint that:
    Checks if the book exists, returns 404 if not
    Checks if available is true, returns 409 Conflict with message "Book is
    not available" if not
    Creates a BorrowRecord and sets available = false on the book in a single
    @Transactional reactive pipeline
    POST /api/v1/books/{id}/return?userId= endpoint that:
    Finds the open borrow record for this book and user where returned_at
    is null
    Sets returned_at = now() and sets available = true on the book, again in a
    single transaction
    All errors handled via .onError() on the router, not @ControllerAdvice*/

    /*Problem 6
    Extend Part One with the following:
    Add a GET /api/v1/books/stream SSE endpoint that streams all currently
    available books from the database as a live feed
    ------------------------------------------------------------
    Add a WebClient call to a fictional UserService at https://api.userservice.com to
    validate that the user exists before allowing a borrow. If UserService returns
    404, return 400 Bad Request with message "User does not exist". If
    UserService is down (5xx), allow the borrow to proceed anyway as a
    fallback so the library does not go offline because of a user service outage
    Homework for Spring WebFlux 3

    Add a GET /api/v1/books/{id}/profile endpoint that uses Mono.zip to fetch the
    book from the database and the author details from a fictional
    AuthorService simultaneously and returns a combined BookProfileResponse
    Add retry with 2 attempts and 500ms backoff on the AuthorService call only*/

	public static void main(String[] args) {
		SpringApplication.run(ReactiveLibraryServiceApplication.class, args);
	}

}
