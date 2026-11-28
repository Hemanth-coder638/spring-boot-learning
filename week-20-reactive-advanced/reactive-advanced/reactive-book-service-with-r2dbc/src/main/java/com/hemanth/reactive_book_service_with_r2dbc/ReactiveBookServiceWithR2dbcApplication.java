package com.hemanth.reactive_book_service_with_r2dbc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ReactiveBookServiceWithR2dbcApplication {
    /*Problem 3 - R2DBC (Database Layer)
    Extend Problem 2 with a real PostgreSQL database using R2DBC.
            Homework for Spring WebFlux 1
    Tasks:
    Write schema.sql for the books table with created_at and updated_at columns
    Create the Book entity with @CreatedDate and @LastModifiedDate and enable
    auditing
    Add a derived query method to find books by author
    Add a @Query method that finds all books where price is between a min and
    max value
    Make sure create checks for duplicate titles and returns a meaningful error if
    the title already exists*/

    /*Problem 4 - WebClient (External Calls)
    Your BookService needs to enrich each book response with author details fetched
    from a fictional external AuthorService running at https://api.authorservice.com .
    Tasks:
    Configure a WebClient bean for AuthorService with a 3 second response timeout
    and connection timeout of 2 seconds
    Create an AuthorServiceClient with a method getAuthorDetails(String authorName)
    returning Mono<AuthorDetails>
    Handle 404 from AuthorService by returning a default AuthorDetails object with
    only the name populated instead of propagating the error
    Handle 5xx from AuthorService by retrying up to 2 times with 300ms backoff
    before falling back to the default*/

    public static void main(String[] args) {
		SpringApplication.run(ReactiveBookServiceWithR2dbcApplication.class, args);
	}

}
