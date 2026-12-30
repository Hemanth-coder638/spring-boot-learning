# Problem 6 -- Advanced Reactive Library Service
## Screen Recording of Coding Part

https://github.com/user-attachments/assets/bd3cae8b-2c88-4f56-8bbb-57990da974a2

## Screen Recording of Output Part

https://github.com/user-attachments/assets/cc335343-a75b-4230-bc46-b74a06b24552

## Overview

This is the second part of my Advanced Reactive Library Service homework. In Problem 5, I created the basic Library Service with book borrowing and returning functionality. In Problem 6, I extended that implementation by adding Server-Sent Events (SSE), reactive communication with external services using `WebClient`, retry handling, and a book profile endpoint.

I wanted to keep the implementation modular instead of putting all the logic inside a single service class. Therefore, I used separate client classes for external service communication, DTOs for transferring data, and the existing handler-router-service structure.

The implementation builds on the Library Service created in Problem 5. I reused the existing PostgreSQL `books` table and kept the book catalogue in the Book Service rather than creating another copy of the catalogue.

## My Approach to Solving Problem 6

Before writing the code, I divided the problem into four independent requirements. This helped me implement and test each feature separately without disturbing the existing borrowing and returning functionality from Problem 5.

My implementation plan was:

1. **Understand the existing implementation:** I first reviewed the existing LibraryService, BookHandler, BookRouter, database configuration, and WebClient setup from Problem 5.
2. **Implement the SSE endpoint:** I planned to retrieve only available books from PostgreSQL and return the results as a `Flux` with the `text/event-stream` response content type.
3. **Add UserService validation:** I created a separate `UserServiceClient` so that user validation would happen before the borrowing operation. I also planned different behaviours for successful responses, `404`, server errors, and connection failures.
4. **Implement the book profile endpoint:** I created DTOs to represent author information and the combined book profile. I then used `Mono.zip()` to combine the book and author information.
5. **Add retry handling:** I applied retry specifically to the AuthorService WebClient call, using two retries and a 500ms initial backoff.
6. **Test each requirement:** I used WireMock to simulate the fictional external services and Postman to verify the Library Service endpoints and their responses.

I followed this order because each requirement could be implemented and tested independently. It also made debugging easier when an external service returned an unexpected response.

## Project Architecture

I followed a layered architecture to keep request handling, business logic, database operations, and external-service communication separate.

### Architecture Diagram

```mermaid
flowchart TD
    A[Postman / API Client]

    subgraph LibraryService["Library Service - Port 8087"]
        B[BookRouter]
        C[BookHandler]
        D[LibraryService]
        E[BookServiceClient]
        F[UserServiceClient]
        G[AuthorServiceClient]
        H[WebClientConfig]
        I[DTOs]
    end

    subgraph External["External Services - Simulated Locally"]
        J[Book Service - Port 7066]
        K[UserService - WireMock]
        L[AuthorService - WireMock]
    end

    M[(PostgreSQL - reactive_book_db)]

    A --> B
    B --> C
    C --> D

    D --> E
    D --> F
    D --> G

    H -. Configures .-> E
    H -. Configures .-> F
    H -. Configures .-> G

    D --> I

    E --> J
    J --> M

    D --> M
    F --> K
    G --> L
```

### Responsibilities of the Main Layers

| Component | Responsibility |
|---|---|
| `BookRouter` | Defines the functional API routes and connects them to handler methods. |
| `BookHandler` | Handles incoming requests, extracts path variables and query parameters, and builds HTTP responses. |
| `LibraryService` | Contains the borrowing, returning, SSE, and book profile business logic. |
| `BookServiceClient` | Communicates with the existing Book Service using WebClient. |
| `UserServiceClient` | Validates users before allowing book borrowing and handles fallback scenarios. |
| `AuthorServiceClient` | Retrieves author information and applies retry and fallback handling. |
| `WebClientConfig` | Creates and configures separate WebClient beans for the different services. |
| DTO classes | Transfer book, author, and combined profile information between application layers. |
| `BorrowRecord` | Represents a book borrowing record stored in PostgreSQL. |

### Request Flow

When a request reaches the Library Service, it first matches a route defined in `BookRouter`. The router forwards the request to the appropriate method in `BookHandler`.

The handler extracts and validates the required request information and calls `LibraryService` to perform the business operation.

Whenever external communication is required, `LibraryService` uses the appropriate client class. The client uses its configured WebClient bean to communicate with the corresponding service.

This separation makes the implementation easier to maintain and allows me to test external-service behaviour independently using WireMock.

## Technology Stack

- Java 24
- Spring Boot 4.2.0
- Spring WebFlux
- Project Reactor (`Mono` and `Flux`)
- Spring `WebClient`
- Spring R2DBC
- PostgreSQL
- WireMock Standalone 3.13.1
- Postman
- Lombok

## Implementation

### 1. Available Books SSE Endpoint

I added the following endpoint:

```http
GET /api/v1/books/stream
```

The handler sets the response content type to `text/event-stream` and returns the `Flux<BookResponse>` produced by `LibraryService`.

The service queries the `books` table for records where `available = TRUE`, maps the rows to `BookResponse`, and emits the results as Server-Sent Events.

This endpoint returns the currently available books from the database when the request is made. The implemented database query is a finite query; it does not continuously watch the table for later changes.

### 2. UserService Validation Before Borrowing

I added a dedicated `UserServiceClient` that uses a qualified WebClient bean to call the fictional UserService.

The borrow flow validates the user before starting the database borrow operation. This prevents borrowing when the UserService confirms that the requested user does not exist.

The response handling is:

| UserService result | Library Service behaviour |
|---|---|
| `200 OK` | Continue with the borrow operation. |
| `404 Not Found` | Return `400 Bad Request` with `"User does not exist"`. |
| `5xx Server Error` | Allow the borrow operation as a fallback. |
| Connection failure | Allow the borrow operation as a fallback. |

For local testing, I used WireMock at `http://localhost:8089` instead of calling the fictional external service. The configured URL can be changed to the assignment's fictional URL when connecting to a real service.

The borrow operation still uses the reactive transaction so that the book availability update and borrow record insertion are handled together.

### 3. Book Profile Endpoint Using Mono.zip()

I added the following endpoint:

```http
GET /api/v1/books/{id}/profile
```

I created two DTO classes:

- `AuthorDetails` -- holds the author information returned by AuthorService.
- `BookProfileResponse` -- combines a `BookResponse` and its `AuthorDetails`.

The `LibraryService` retrieves the requested book from PostgreSQL and then requests author details using `AuthorServiceClient`. I used `Mono.zip()` to combine the book result and author result into a single `BookProfileResponse`.

The `BookHandler` validates the book ID and returns the combined response.

**Execution detail:** The author lookup uses the author name obtained from the database book record. Therefore, the database lookup happens first; `Mono.zip()` combines the resulting book publisher with the AuthorService publisher. This implementation combines both results reactively, but the two underlying lookups do not start simultaneously.

### 4. AuthorService Retry

I applied retry to the AuthorService request only inside `AuthorServiceClient`.

```java
.retryWhen(
    Retry.backoff(2, Duration.ofMillis(500))
        .filter(exception ->
            exception instanceof WebClientResponseException ex
                && ex.getStatusCode().is5xxServerError()
        )
        .onRetryExhaustedThrow(
            (retryBackoffSpec, retrySignal) -> retrySignal.failure()
        )
)
```

`Retry.backoff(2, Duration.ofMillis(500))` means two retries after the initial request:

1. Initial request.
2. First retry after approximately 500ms.
3. Second retry after approximately 1 second.

The retry filter applies to HTTP `5xx` responses. Once retries are exhausted, the original exception is propagated so the fallback can return default author details.

I also added fallback handling so that an AuthorService failure does not unnecessarily prevent the book profile endpoint from returning a response.

The implemented fallback behaviour is:

- `200 OK` -- return the author details received from AuthorService.
- `404 Not Found` -- return default author details containing the requested author name.
- `5xx` after the retries -- return default author details.
- Other errors -- propagate the error.

## API Endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/v1/books/{id}/borrow?userId={userId}` | Validate user and borrow a book. |
| `POST` | `/api/v1/books/{id}/return?userId={userId}` | Return a borrowed book. |
| `GET` | `/api/v1/books/stream` | Stream currently available books as SSE. |
| `GET` | `/api/v1/books/{id}/profile` | Return book information with author details. |

## Testing with Postman and WireMock

I used WireMock Standalone 3.13.1 to simulate the fictional services locally. This allowed me to test different HTTP responses and connection failures without depending on real external services.

### UserService Tests

| Test | WireMock behaviour | Expected result | Result |
|---|---|---|---|
| User exists | Returns `200 OK` | Borrow is allowed. | Passed |
| User does not exist | Returns `404 Not Found` | Library Service returns `400 Bad Request` with `"User does not exist"`. | Passed |
| UserService server error | Returns `500 Internal Server Error` | Borrow is allowed as a fallback. | Passed |
| UserService connection failure | Resets the connection | Borrow is allowed as a fallback. | Passed |

### Book Profile and AuthorService Tests

- **Successful AuthorService response:** I verified that the API returned the book and author details in one `BookProfileResponse`.
- **AuthorService `500` response:** I verified the retry behaviour and the default author-details fallback after retry exhaustion.
- **Retry verification:** I checked WireMock's request journal to confirm the initial request plus two retries.

### SSE Test

I called `GET /api/v1/books/stream` in Postman and verified that available books were returned as separate SSE events.

## Running the Application Locally

1. Start PostgreSQL and make sure the `reactive_book_db` database is available.
2. Start the Book Service on port `7066`.
3. Start WireMock Standalone on port `8089` for local external-service simulation.
4. Configure the service URLs in `application.properties`:

   - `book.service.base-url=http://localhost:7066`
   - `user.service.base-url=http://localhost:8089`
   - `author.service.base-url=http://localhost:8089`

5. Start the Library Service on port `8087`.
6. Use Postman to call the endpoints listed above.

The fictional UserService and AuthorService URLs in the homework are represented locally by WireMock during testing.

## Project Structure

```text
reactive-library-service
└── src
    └── main
        ├── java
        │   └── com.hemanth.reactive_library_service
        │       ├── client
        │       │   ├── BookServiceClient
        │       │   ├── UserServiceClient
        │       │   └── AuthorServiceClient
        │       ├── config
        │       │   └── WebClientConfig
        │       ├── dto
        │       │   ├── BookResponse
        │       │   ├── AuthorDetails
        │       │   └── BookProfileResponse
        │       ├── entity
        │       │   └── BorrowRecord
        │       ├── handler
        │       │   └── BookHandler
        │       ├── repository
        │       ├── router
        │       │   └── BookRouter
        │       └── service
        │           └── LibraryService
        └── resources
            └── application.properties
```

## What I Learned

While implementing Problem 6, I improved my understanding of several Spring WebFlux and Project Reactor concepts:

- Returning a `Flux` as an SSE response using Spring WebFlux.
- Integrating external services using qualified `WebClient` beans.
- Handling external-service `404`, `5xx`, and connection failures reactively.
- Applying fallback behaviour so a UserService outage does not unnecessarily stop book borrowing.
- Combining reactive results with `Mono.zip()`.
- Applying retry with exponential backoff to a specific WebClient call.
- Understanding the difference between retries and the initial request.
- Testing reactive service integrations using WireMock and Postman.
- Organising an application into separate router, handler, service, client, and DTO layers.

## Conclusion

Problem 6 helped me extend the Library Service beyond basic database operations. I implemented an SSE endpoint for available books, added external UserService validation before borrowing, created a book profile endpoint using `Mono.zip()`, and implemented retry and fallback handling for AuthorService communication.

I followed a step-by-step implementation approach and tested the different scenarios locally using Postman and WireMock.

Through this problem, I gained more practical experience with Spring WebFlux, Project Reactor, reactive database access, WebClient communication, and handling failures in distributed applications.
