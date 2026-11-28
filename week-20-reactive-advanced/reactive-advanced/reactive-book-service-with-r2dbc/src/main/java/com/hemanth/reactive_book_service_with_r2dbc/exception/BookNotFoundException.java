package com.hemanth.reactive_book_service_with_r2dbc.exception;

public class BookNotFoundException extends RuntimeException {
    public BookNotFoundException(Long id) {
        super("Book not found with id: "+id);
    }
}
