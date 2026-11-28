package com.hemanth.reactive_library_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthorDetails {
    private String name;
    private String biography;
    private String nationality;
    private String birthDate;
}
