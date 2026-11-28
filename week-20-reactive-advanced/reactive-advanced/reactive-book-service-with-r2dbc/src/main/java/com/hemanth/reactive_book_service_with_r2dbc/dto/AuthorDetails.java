package com.hemanth.reactive_book_service_with_r2dbc.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuthorDetails {
    private String name;
    private String biography;
    private String nationality;
    private String birthDate;
}
