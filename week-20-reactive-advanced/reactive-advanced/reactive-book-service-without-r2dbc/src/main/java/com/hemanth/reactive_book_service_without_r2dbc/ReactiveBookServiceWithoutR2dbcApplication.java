package com.hemanth.reactive_book_service_without_r2dbc;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class ReactiveBookServiceWithoutR2dbcApplication {
    /*Problem 2 - Reactive REST API
    Build a reactive REST API for a Book entity with fields id , title , author , and price .
            Tasks:
    Create the full annotation-based WebFlux controller with GET all, GET by id,
            POST, PUT, DELETE
    GET all must support an optional ?author= query param to filter results
    If a book is not found by id, return a proper 404 with a JSON error body, not
    an empty response
    Add a /stream/books endpoint that emits all books as a Server-Sent Event
    stream
    Validate that title and author are not blank and price is greater than zero,
return 400 with field-level error messages on failure*/

	public static void main(String[] args) {
		SpringApplication.run(ReactiveBookServiceWithoutR2dbcApplication.class, args);
	}

}
