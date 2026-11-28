package com.hemanth.reactive_book_service_with_r2dbc.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;


@AllArgsConstructor
@Getter
public class BookResponse {
    private Long id;
    private String title;
    private String author;
    private BigDecimal price;

    private Boolean available;

    //Additional information fetching from external AuthorService
    private AuthorDetails authorDetails;

}
