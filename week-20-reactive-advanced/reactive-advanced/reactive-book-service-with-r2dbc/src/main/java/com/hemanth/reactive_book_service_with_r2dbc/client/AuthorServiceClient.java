package com.hemanth.reactive_book_service_with_r2dbc.client;

import com.hemanth.reactive_book_service_with_r2dbc.dto.AuthorDetails;

import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@Component
public class AuthorServiceClient {

    private final WebClient authorServiceWebClient;

    public AuthorServiceClient(WebClient authorServiceWebClient) {
        this.authorServiceWebClient = authorServiceWebClient;
    }

    public Mono<AuthorDetails> getAuthorDetails(String authorName) {

        AuthorDetails defaultAuthor = AuthorDetails.builder()
                .name(authorName)
                .build();

        return authorServiceWebClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/authors")
                        .queryParam("name", authorName)
                        .build())
                .exchangeToMono(response -> {

                    HttpStatusCode status = response.statusCode();

                    // Handling 404 without retry
                    if (status.value() == 404) {
                        return Mono.just(defaultAuthor);
                    }

                    // Handling HTTP 5xx errors
                    if (status.is5xxServerError()) {
                        return response.createException()
                                .flatMap(error ->
                                        Mono.<AuthorDetails>error(error)
                                );
                    }

                    // Handling other HTTP 4xx errors
                    if (status.is4xxClientError()) {
                        return response.createException()
                                .flatMap(error ->
                                        Mono.<AuthorDetails>error(error)
                                );
                    }

                    // Handling successful response
                    if (status.is2xxSuccessful()) {
                        return response.bodyToMono(AuthorDetails.class)
                                .defaultIfEmpty(defaultAuthor);
                    }

                    // Handling any other unexpected status
                    return response.createException()
                            .flatMap(error ->
                                    Mono.<AuthorDetails>error(error)
                            );
                })

                // Retrying only HTTP 5xx errors
                .retryWhen(
                        Retry.backoff(2, Duration.ofMillis(300))
                                .filter(this::isServerError)
                                .onRetryExhaustedThrow(
                                        (spec, signal) -> signal.failure()
                                )
                )

                // After both retries fail, returning default details
                .onErrorResume(
                        this::isServerError,
                        error -> Mono.just(defaultAuthor)
                );
    }

    private boolean isServerError(Throwable error) {

        return error instanceof WebClientResponseException exception
                && exception.getStatusCode().is5xxServerError();
    }
}