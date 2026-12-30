# Problem 4 -- WebClient Integration
## Screen Recording of Coding Part

https://github.com/user-attachments/assets/74bcaeb0-6e07-4fcb-94bc-a572534896b6

## Screen Recording of Output Part

https://github.com/user-attachments/assets/e4328878-859a-433c-9302-56003524e0dd

## Project Overview

In this problem, I integrated an external AuthorService with my existing
reactive Book Service using Spring WebFlux `WebClient`.

Whenever I fetch a book, my application also calls the AuthorService
using the book's author name and includes the returned author
information in the book response. Since the given AuthorService URL is
fictional, I used WireMock to simulate the external service and test
different HTTP responses.

## What I Implemented

### 1. WebClient Configuration

I created `WebClientConfig` to configure the `WebClient` used to
communicate with AuthorService.

-   Configured the AuthorService base URL through application
    properties.
-   Set a 2-second connection timeout.
-   Set a 3-second response timeout.
-   Added read and write timeout handlers.

**WebClient** is a non-blocking HTTP client provided by Spring WebFlux.
It allows my application to make HTTP requests without blocking the
reactive execution flow.

### 2. Author Details DTO

I created `AuthorDetails` to represent the data returned by
AuthorService:

-   `name`
-   `biography`
-   `nationality`
-   `birthDate`

I also added `authorDetails` to `BookResponse` so that the book API can
return both book information and the corresponding author details.

### 3. AuthorServiceClient

I created `AuthorServiceClient` to keep the external API communication
separate from the book business logic.

Inside `getAuthorDetails()`, I:

-   Send a GET request to `/api/authors`.
-   Pass the author name as a query parameter.
-   Convert a successful response into `AuthorDetails`.
-   Return a default author object when AuthorService responds with HTTP
    404.
-   Retry HTTP 5xx errors up to 2 times with backoff.
-   Return the default author object if all HTTP 5xx retry attempts
    fail.
-   Allow other HTTP 4xx errors to propagate.

**Retry** means attempting a failed operation again. In my
implementation, `Retry.backoff(2, Duration.ofMillis(300))` allows two
retry attempts after the initial request. Therefore, a persistent HTTP
500 response can result in three total requests.

**Backoff** means waiting for a configured delay before making another
attempt. It helps avoid immediately sending repeated requests to a
failing service.

### 4. Integration with BookService

I updated `BookService` to use `AuthorServiceClient`.

My `mapToResponse()` method now returns `Mono<BookResponse>` because
fetching author details is an asynchronous operation.

I used `flatMap()` to combine the book data with the author details
without blocking the reactive flow. I also updated the book retrieval
methods to work with this asynchronous mapping.

## Testing with WireMock and Postman

The actual AuthorService URL provided in the homework is fictional, so I
used **WireMock** to create a mock external service on port `8089`.

**WireMock** is a tool used to simulate HTTP APIs. It allows me to
define request conditions and the responses that should be returned,
without depending on a real external service.

I used Postman to create and verify the mock mappings and to call my
Book Service API.

  -----------------------------------------------------------------------
  Scenario                Mock AuthorService      Expected behaviour
                          response                
  ----------------------- ----------------------- -----------------------
  Successful response     HTTP 200 with author    Book response contains
                          details                 the full author details

  Author not found        HTTP 404                Returns default author
                                                  details with the name
                                                  populated

  Client error            HTTP 400                Error is propagated; it
                                                  is not retried

  Server error            HTTP 500                Retries twice, then
                                                  returns default author
                                                  details
  -----------------------------------------------------------------------

For the HTTP 500 scenario, I also used WireMock's request-count endpoint
to verify the retry behaviour. The expected count is **3**: one initial
request and two retries.

## Screen Recording -- What I Demonstrated

In my screen recording, I first show the project structure and the
classes used for the WebClient integration. Then I explain and implement
the WebClient configuration, the `AuthorDetails` DTO, and the
`AuthorServiceClient` response-handling and retry logic.

After integrating the client into `BookService` and updating
`BookResponse`, I configure and start WireMock. I create mock responses
for the different HTTP status scenarios and use Postman to test the Book
Service endpoints.

Finally, I verify the successful author-details response, the fallback
behaviour for HTTP 404 and HTTP 500, and the number of requests made
during the HTTP 500 retry scenario.

## Key Learning

Through this problem, I learned how to call an external REST API using
Spring WebFlux `WebClient`, handle HTTP status codes, configure
timeouts, implement retry with backoff, and combine multiple
asynchronous operations using `Mono` and `flatMap()`.

Most importantly, I understood how to integrate an external service into
a reactive application without using blocking calls.
