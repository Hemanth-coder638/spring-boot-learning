package com.hemanth.reactive_library_service.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {
    @Value("${book.service.base-url}")
    private String bookServiceBaseUrl;

    @Bean("bookServiceWebClient")
    public WebClient bookServiceWebClient(){
        return WebClient.builder()
                .baseUrl(bookServiceBaseUrl)
                .build();
    }

    @Bean("userServiceWebClient")
    public WebClient userServiceWebClient(@Value("${user.service.base-url}") String baseUrl){
           return WebClient.builder().baseUrl(baseUrl).build();
    }

    @Bean("authorServiceWebClient")
    public WebClient authorServiceWebClient(@Value("${author.service.base-url}") String baseUrl){
        return WebClient.builder()
                .baseUrl(baseUrl).build();
    }
}
