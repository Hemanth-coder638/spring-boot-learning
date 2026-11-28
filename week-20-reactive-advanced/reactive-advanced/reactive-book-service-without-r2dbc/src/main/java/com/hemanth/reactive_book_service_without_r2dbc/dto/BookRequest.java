package com.hemanth.reactive_book_service_without_r2dbc.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@RequiredArgsConstructor
@Getter
@Setter
public class BookRequest {
    @NotBlank(message="Book title cannot be blank")
    private  String title;

    @NotBlank(message="Author name cannot be blank")
    private String author;

    @NotNull(message="Book price is required")
    @DecimalMin(value="0.0",inclusive = false,message = "Book price must be greater than zero")
    private BigDecimal price;

}
