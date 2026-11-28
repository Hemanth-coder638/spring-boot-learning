package com.hemanth.reactive_book_service_with_r2dbc.dto;

import java.time.Instant;
import java.util.Map;

public record ApiError(Instant timestamp, int status, String error, String message, Map<String,String> fieldErrors) {
}
