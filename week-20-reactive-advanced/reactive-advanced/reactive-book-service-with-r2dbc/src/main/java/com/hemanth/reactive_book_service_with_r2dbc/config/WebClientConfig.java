package com.hemanth.reactive_book_service_with_r2dbc.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.WriteTimeoutHandler;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.TimeUnit;


@Configuration
public class WebClientConfig {
    @Value("${author.service.base-url:http://localhost:8089}")
    private String authorServiceBaseUrl;

    @Bean
    public WebClient authorServiceWebClient(){
        HttpClient httpClient= HttpClient.create().option(ChannelOption.CONNECT_TIMEOUT_MILLIS,2000)
                .responseTimeout(Duration.ofSeconds(3))
                .doOnConnected(connection -> connection
                        .addHandlerFirst(new WriteTimeoutHandler(3, TimeUnit.SECONDS)));
        return WebClient.builder().baseUrl(authorServiceBaseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient)).build();

    }
}
