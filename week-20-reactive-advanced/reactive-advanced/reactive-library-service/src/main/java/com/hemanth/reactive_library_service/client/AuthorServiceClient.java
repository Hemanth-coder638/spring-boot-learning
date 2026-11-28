package com.hemanth.reactive_library_service.client;

import com.hemanth.reactive_library_service.dto.AuthorDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;

@Component
public class AuthorServiceClient {
    private final WebClient authorServiceWebClient;

    public AuthorServiceClient(@Qualifier("authorServiceWebClient")WebClient
                                       authorServiceWebClient){
        this.authorServiceWebClient=authorServiceWebClient;
    }
    //Fetching author details from AuthorService
    public Mono<AuthorDetails> getAuthorDetails(String authorName){
        return authorServiceWebClient.get()
                .uri(uriBuilder-> uriBuilder.path("/api/authors")
                        .queryParam("name",authorName)
                        .build())
                .retrieve()
                .bodyToMono(AuthorDetails.class)
                //Retry only when AuthorService returns 5xx
                .retryWhen(Retry.backoff(2, Duration.ofMillis(500))
                        .filter(exception->exception instanceof WebClientResponseException ex
                        && ex.getStatusCode().is5xxServerError())
                        //Propagating the original exception after retries
                        .onRetryExhaustedThrow(
                                (retryBackoffSpec, retrySignal) ->
                                retrySignal.failure())
                )
                //If author is not found,return default author details
                .onErrorResume(WebClientResponseException.NotFound.class,exception ->
                   Mono.just(defaultAuthorDetails(authorName))
                )

                //If AuthorService remains unavailable after retries
                .onErrorResume(WebClientResponseException.class,exception -> {
                    if(exception.getStatusCode().is5xxServerError()){
                        return Mono.just(defaultAuthorDetails(authorName));
                    }
                    return Mono.error(exception);
                });
    }

    //Creating default author details
    private AuthorDetails defaultAuthorDetails(String authorName){
        return AuthorDetails.builder()
                .name(authorName).build();
    }

}
