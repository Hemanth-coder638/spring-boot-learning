package com.hemanth.reactive_book_service_with_r2dbc.client;


import com.github.tomakehurst.wiremock.WireMockServer;
import com.hemanth.reactive_book_service_with_r2dbc.dto.AuthorDetails;
import com.sun.security.jgss.AuthorizationDataEntry;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static org.junit.jupiter.api.Assertions.*;


public class AuthorServiceClientTest {
    private WireMockServer wireMockServer;
    private AuthorServiceClient authorServiceClient;

    @BeforeEach
    void setUP() {
        //Starting wireMock on a random available port
        wireMockServer = new WireMockServer(options().dynamicPort());
        wireMockServer.start();
        //Creating WebClient pointing to WireMock
        WebClient webClient = WebClient.builder().baseUrl(wireMockServer.baseUrl()).build();
        authorServiceClient = new AuthorServiceClient(webClient);
    }

    @AfterEach
    void tearDown() {
        //Stoping wiremock after every test

        if (wireMockServer != null && wireMockServer.isRunning()) {
            wireMockServer.stop();
        }

    }

    @Test
    void shouldReturnAuthorDetailsWhenStatusIs200() {

        wireMockServer.stubFor(
                get(urlPathEqualTo("/api/authors"))
                        .withQueryParam("name", equalTo("R. K. Narayan"))
                        .willReturn(
                                okJson("""
                                        {
                                            "name": "R. K. Narayan",
                                            "biography": "Indian writer",
                                            "nationality": "Indian",
                                            "birthDate": "1906-10-10"
                                        }
                                        """)
                        )
        );
        AuthorDetails result=authorServiceClient.getAuthorDetails("R. K. Narayan")
                .block();
        assertNotNull(result);
        assertEquals("R. K. Narayan",result.getName());
        assertEquals("Indian",result.getNationality());
        wireMockServer.verify(1,getRequestedFor(urlPathEqualTo("/api/authors")));
    }
    @Test
    void shouldReturnDefaultDetailsWhenStatusIs404(){
        wireMockServer.stubFor(get(urlPathEqualTo("/api/authors"))
                .willReturn(notFound()));
        AuthorDetails result=authorServiceClient.getAuthorDetails("Unknown Author")
                .block();
        assertNotNull(result);
        assertEquals("Unknown Author",result.getName());
        assertNull(result.getBiography());
        assertNull(result.getNationality());
        //404 should not be retried
        wireMockServer.verify(1,getRequestedFor(urlPathEqualTo("/api/authors")));

    }
    @Test
    void shouldRetryTwiceAndReturnDefaultWhenStatusIs500() {

        wireMockServer.stubFor(
                get(urlPathEqualTo("/api/authors"))
                        .willReturn(serverError())
        );

        AuthorDetails result = authorServiceClient
                .getAuthorDetails("Unknown Author")
                .block();

        assertNotNull(result);
        assertEquals("Unknown Author", result.getName());
        assertNull(result.getBiography());

        // Initial request + 2 retries = 3 requests
        wireMockServer.verify(
                3,
                getRequestedFor(urlPathEqualTo("/api/authors"))
        );
    }
}
