package com.hemanth.reactive_library_service.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookProfileResponse {
    private BookResponse book;
    private AuthorDetails authorDetails;
}
