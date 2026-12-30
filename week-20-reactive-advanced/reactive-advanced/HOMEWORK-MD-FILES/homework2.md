# Reactive Book Service – Problem 2 (Without R2DBC)
## Screen Recording of Coding Part

https://github.com/user-attachments/assets/5a08e8b9-28f2-4ec0-9a35-45404444196b

## Screen Recording of Output Part

https://github.com/user-attachments/assets/018d52f1-d036-4c9b-b2ed-b1e5910e936d

## Project Story

In this homework, I built a fully reactive REST API for managing books using Spring WebFlux. I started with in-memory storage because my first goal was to understand reactive request handling, CRUD operations, validation, error responses, and Server-Sent Events without adding database complexity.

I approached the homework step by step. First, I designed the Book model and the API structure. Then I implemented the service and controller layers, added validation and centralized exception handling, and finally created an SSE endpoint to stream book data.

## 1. My Implementation Plan

Before writing the code, I divided the problem into smaller stages so that I could complete and test each responsibility independently.

1. **Design the Book data model** – I started by defining the four required fields: `id`, `title`, `author`, and `price`.
2. **Create request and response DTOs** – I separated incoming request data from the response returned by the API. I also placed the validation rules on the request DTO.
3. **Build the service layer** – I moved the book-management logic into `BookService` so that the controller would focus on handling HTTP requests and responses.
4. **Build the annotation-based WebFlux controller** – I exposed the required GET, POST, PUT, and DELETE endpoints.
5. **Add request validation** – I added rules to reject blank titles, blank authors, and prices that are not greater than zero.
6. **Handle errors centrally** – I added exception handling so that missing books and invalid requests return meaningful JSON error responses.
7. **Add reactive streaming** – I created the `/stream/books` endpoint to emit book data as Server-Sent Events.
8. **Test the API** – I checked the normal CRUD flow, author filtering, validation failures, missing IDs, and the streaming endpoint.

Following this plan helped me complete the reactive REST API first. I could then move to the next homework and replace the temporary in-memory storage with PostgreSQL.

## 2. Technology Stack

For this implementation, I used:

- Java
- Spring Boot
- Spring WebFlux
- Project Reactor (`Mono` and `Flux`)
- Jakarta Bean Validation
- Lombok (where used)

## 3. Application Design

I followed a layered architecture to keep HTTP handling, business logic, and data storage separate.

```text
Client
  |
  v
BookController
  |
  v
BookService
  |
  v
In-memory Book Store
(ConcurrentHashMap + AtomicLong)
```

### Why I Chose In-Memory Storage

For Problem 2, I used a `ConcurrentHashMap<Long, Book>` to store books while the application is running. I used an `AtomicLong` to generate a unique ID whenever a new book is created.

I chose this approach because the main objective of this problem was to learn WebFlux and reactive API development. By avoiding database configuration at this stage, I could concentrate on the reactive flow between the controller and service.

This storage is temporary. When I stop or restart the application, the in-memory collection is cleared and the data is lost.

## 4. Reactive Types I Used

I used Reactor's `Mono` and `Flux` as the return types in the reactive application.

- **`Mono<T>`** represents zero or one result. I used it for operations such as finding a book by ID, creating a book, updating a book, and deleting a book.
- **`Flux<T>`** represents zero to many results. I used it for retrieving all books, filtering books by author, and streaming multiple books.

By returning these publisher types, I kept the request flow reactive instead of blocking the thread to return ordinary objects or collections.

## 5. REST API Endpoints I Implemented

Base URL: `/api/v1/books`

| Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/books` | Retrieve all books |
| GET | `/api/v1/books?author=R. K. Narayan` | Retrieve books matching an author |
| GET | `/api/v1/books/{id}` | Retrieve one book by ID |
| POST | `/api/v1/books` | Create a book |
| PUT | `/api/v1/books/{id}` | Update an existing book |
| DELETE | `/api/v1/books/{id}` | Delete a book |
| GET | `/api/v1/books/stream/books` | Stream books as Server-Sent Events |

### Optional Author Filter

I made the `author` query parameter optional. When the client does not provide an author value, the API returns all books. When the client provides an author, the service filters the books using that value.

Example request:

```http
GET /api/v1/books?author=R. K. Narayan
```

This allowed me to support both retrieving the complete book collection and retrieving books for a particular author through the same GET endpoint.

## 6. Request Validation I Added

I added validation rules to the request DTO so invalid data would be rejected before the service performed a create or update operation.

The rules are:

- `title` must not be blank.
- `author` must not be blank.
- `price` must be provided.
- `price` must be greater than zero.

I used `@Valid` on the controller request body to trigger validation.

When validation fails, the API returns HTTP `400 Bad Request` with field-level messages. This helps the client identify which input needs correction.

Example error response shape:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "Validation failed",
  "fieldErrors": {
    "title": "Book title cannot be blank",
    "price": "Book price must be greater than zero"
  }
}
```

## 7. Not-Found Error Handling

I also handled the case where a client requests a book ID that does not exist.

When the service cannot find the requested book, it raises a `BookNotFoundException`. I handled this exception through the global exception handler.

Instead of returning an empty response, the API returns:

- HTTP status: `404 Not Found`
- A JSON error body containing the timestamp, status, error name, and message.

This makes the API response clear and useful to the client because it explains why the requested book could not be returned.

## 8. Server-Sent Events (SSE)

I added the `/stream/books` endpoint to demonstrate reactive streaming.

The endpoint returns:

```java
Flux<ServerSentEvent<BookResponse>>
```

I used `Flux` because the endpoint can emit multiple book events. Each event contains:

- An event ID based on the book ID.
- An event name such as `book`.
- The book response as event data.

The endpoint uses the `text/event-stream` media type. This allows a client to receive events over a streaming HTTP response rather than waiting for one ordinary JSON response containing the complete collection.

## 9. What I Learned from This Problem

While completing Problem 2, I practised:

- Creating annotation-based REST endpoints using Spring WebFlux.
- Understanding when to use `Mono` and when to use `Flux`.
- Separating controller responsibilities from service-layer business logic.
- Validating request DTOs using Jakarta Bean Validation.
- Returning structured JSON errors for `400 Bad Request` and `404 Not Found`.
- Using `ConcurrentHashMap` and `AtomicLong` for temporary in-memory storage.
- Streaming multiple events using Server-Sent Events.

## 10. Limitation and Next Step

The main limitation of my Problem 2 implementation is that the in-memory collection does not provide permanent storage. All book data is lost when the application stops or restarts.

After completing this version, my next step was to introduce PostgreSQL using Spring Data R2DBC. That became the focus of Problem 3, where I replaced the temporary in-memory storage with a reactive database layer.

---
