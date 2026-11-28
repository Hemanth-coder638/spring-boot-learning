package com.hemanth.reactive_library_service.client;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;

@Component
public class UserServiceClient {
    private final WebClient userServiceWebClient;
    public UserServiceClient(@Qualifier("userServiceWebClient")WebClient userServiceWebClient){
        this.userServiceWebClient=userServiceWebClient;
    }
    //Validating whether the user exists
    public Mono<Void> validateUser(Long userId){
        return userServiceWebClient.get().uri("/api/v1/users/{id}",userId)
                .retrieve()
                .toBodilessEntity()
                .then()
                //User does not exist Handling 404
                .onErrorMap(WebClientResponseException.NotFound.class
                        ,exception->
                                new ResponseStatusException(HttpStatus.BAD_REQUEST
                                        ,"User does not exist"))
                //UserService server error: allow borrowing
                .onErrorResume(WebClientResponseException.class,exception -> {
                    if(exception.getStatusCode().is5xxServerError()){
                        return Mono.empty();
                    }
                    return Mono.error(exception);
                })
                //UserService connection failure: allow borrowing
                .onErrorResume(WebClientRequestException.class
                        ,exception->Mono.empty());
    }

}
