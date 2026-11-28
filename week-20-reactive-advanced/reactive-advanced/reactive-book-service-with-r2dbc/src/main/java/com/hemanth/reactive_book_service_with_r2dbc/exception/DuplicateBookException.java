package com.hemanth.reactive_book_service_with_r2dbc.exception;

public class DuplicateBookException extends RuntimeException {
    public DuplicateBookException(String title) {
        super("Book already exists with title: "+title);
    }
}
