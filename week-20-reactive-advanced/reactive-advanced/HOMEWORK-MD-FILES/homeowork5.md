# Week 20 – Problem 5: Reactive Library Service

## Screen Recording of Coding Part

https://github.com/user-attachments/assets/4151aef4-3c0b-4ba5-aa79-2cb7780ae7f0

## Screen Recording of Output Part

https://github.com/user-attachments/assets/41a0ad81-643c-48b3-b3e4-ff0cb9131e95

In this screen recording, I demonstrate the borrowing and returning functionality implemented in the Reactive Library Service.

I start by showing the LibraryService application running successfully and connected to the PostgreSQL database. After that, I use Postman to test the borrowing workflow by sending a request with a book ID and user ID.

Once the book is borrowed successfully, I demonstrate what happens when another user tries to borrow the same book. Since the book is already unavailable, the application returns a `409 Conflict` response with the message `"Book is not available"`.

Next, I test the returning functionality. The application finds the active borrowing record, updates its return timestamp, and changes the book's availability back to `true`.

Finally, I try borrowing the same book again to verify that it becomes available after being returned. These tests demonstrate how reactive database operations and transaction management work together in this project.

## Project Overview

The objective of this homework was to build the foundation of a reactive Library Management System using Spring WebFlux and Spring Data R2DBC.

The LibraryService manages book borrowing and returning operations while maintaining the availability status of books. PostgreSQL is used for persistent storage, and reactive programming is implemented using Project Reactor.

In this problem, I focused on understanding functional routing, reactive database operations, and transaction management. I also worked with multiple Spring Boot applications to understand how responsibilities can be separated between services.

## Technologies Used

- Java 24
- Spring Boot 4.2.0
- Spring WebFlux
- Spring Data R2DBC
- PostgreSQL
- Project Reactor (`Mono` and `Flux`)
- WebClient
- Lombok
- Postman

## Project Architecture

The project uses two independent Spring Boot applications:

| Application | Port | Responsibility |
|---|---:|---|
| Reactive Book Service | 7066 | Book catalogue management and author information |
| Reactive Library Service | 8087 | Borrowing and returning books |

The existing BookService is responsible for book-related operations and author information retrieval.

LibraryService handles borrowing and returning operations using the shared PostgreSQL database.

WebClient is configured to communicate with BookService, and a `BookResponse` DTO is used to represent book information received from the service.

**Database:** Both applications use the `reactive_book_db` PostgreSQL database for this homework.

### Architecture Diagram

```mermaid
flowchart TB
    Client["Postman / API Client"]

    subgraph BookApp["Reactive Book Service - Port 7066"]
        BookAPI["Book APIs"]
        BookService["BookService"]
        AuthorClient["AuthorServiceClient"]
        BookAPI --> BookService
        BookService --> AuthorClient
    end

    subgraph LibraryApp["Reactive Library Service - Port 8087"]
        Router["BookRouter"]
        Handler["BookHandler"]
        LibraryService["LibraryService"]
        Transaction["TransactionalOperator"]
        WebClient["BookService WebClient"]

        Router --> Handler
        Handler --> LibraryService
        LibraryService --> Transaction
        LibraryService --> WebClient
    end

    DB[("PostgreSQL<br/>reactive_book_db<br/><br/>books<br/>borrow_records")]

    AuthorService["External AuthorService"]

    Client --> Router
    Client --> BookAPI

    BookService --> DB
    Transaction --> DB
    WebClient --> BookAPI
    AuthorClient --> AuthorService

    classDef app fill:#e8f1ff,stroke:#3974b9,color:#17365d
    classDef database fill:#e8f5e9,stroke:#388e3c,color:#1b5e20
    classDef external fill:#fff3e0,stroke:#ef8c00,color:#663c00

    class BookApp,LibraryApp app
    class DB database
    class AuthorService external
```

The architecture separates book catalogue operations from library borrowing operations. Both services use the same PostgreSQL database for this homework so that the borrowing and returning workflows can update the book availability and borrowing records within one database transaction.

## Database Schema

Two main tables are used.

### 1. books

| Column | Description |
|---|---|
| id | Unique book ID |
| title | Book title |
| author | Author name |
| price | Book price |
| available | Book availability status |
| created_at | Record creation timestamp |
| updated_at | Last modification timestamp |

### 2. borrow_records

| Column | Description |
|---|---|
| id | Unique borrowing record ID |
| book_id | Reference to the borrowed book |
| user_id | User who borrowed the book |
| borrowed_at | Borrowing timestamp |
| returned_at | Return timestamp; NULL while the book is borrowed |

I also created a partial unique index on active borrowing records. This prevents the same book from having multiple active borrowing records at the database level.

## Implementation Details

### 1. Reactive Database Integration

Spring Data R2DBC is used to communicate with PostgreSQL without blocking the application threads.

I created a `BorrowRecord` entity to map the `borrow_records` table and a `BorrowRecordRepository` to provide reactive database access.

The repository includes a custom query to find an active borrowing record using:

- Book ID
- User ID
- `returned_at IS NULL`

This query helps identify whether a particular user currently has an active borrowing record for a specific book.

### 2. Reactive Transaction Management

One important requirement of this homework is maintaining database consistency during borrowing and returning operations.

For this, I configured a `TransactionalOperator` using Spring's reactive transaction manager.

It ensures that multiple database operations execute within a single reactive transaction.

**Borrow transaction:**

1. Check whether the book exists and is available.
2. Update the book's availability to `false`.
3. Insert a new record into `borrow_records`.
4. Commit the transaction.

If inserting the borrowing record fails, the availability update is rolled back.

**Return transaction:**

1. Find the active borrowing record for the given book and user.
2. Update `returned_at` with the current timestamp.
3. Set the book's availability to `true`.
4. Commit the transaction.

If an operation fails, the transaction is rolled back to maintain database consistency.

### 3. Book Borrowing API

**Endpoint:**

`POST /api/v1/books/{id}/borrow?userId=`

This endpoint allows a user to borrow a book.

I implemented the logic to check whether the requested book exists and whether it is currently available.

| Scenario | HTTP Status | Response |
|---|---:|---|
| Book borrowed successfully | 201 Created | BorrowRecord details |
| Book does not exist | 404 Not Found | Book not found |
| Book is already borrowed | 409 Conflict | Book is not available |
| Invalid or missing user ID | 400 Bad Request | Validation error |

**Example request:**

`POST http://localhost:8087/api/v1/books/2/borrow?userId=101`

When the borrowing request succeeds, a new record is created in the `borrow_records` table, and the corresponding book's availability changes to `false`.

### 4. Book Returning API

**Endpoint:**

`POST /api/v1/books/{id}/return?userId=`

This endpoint allows a user to return a previously borrowed book.

The application searches for an active borrowing record using the book ID and user ID, where `returned_at` is NULL.

After finding the record:

- The return timestamp is updated.
- The book availability is changed back to `true`.
- Both operations are committed in one transaction.

**Example request:**

`POST http://localhost:8087/api/v1/books/2/return?userId=101`

**Successful response:**

```json
{
  "message": "Book returned successfully"
}
```

This ensures that only an active borrowing record can be returned.

### 5. Functional Routing with Spring WebFlux

Instead of using annotation-based controllers for the LibraryService borrowing and returning endpoints, I implemented functional routing.

Two important classes are used:

**BookHandler**

- Receives incoming HTTP requests.
- Extracts book ID and user ID.
- Validates the request parameters.
- Calls the corresponding LibraryService methods.
- Builds reactive HTTP responses.

**BookRouter**

- Defines API endpoints using `RouterFunction`.
- Maps HTTP POST requests to handler methods.
- Handles application errors using `.onError()`.

This approach separates request handling, route configuration, and business logic.

### 6. Error Handling

Error handling is implemented through the functional router using `.onError()` rather than `@ControllerAdvice`.

I used `ResponseStatusException` for expected application errors, such as missing books and unavailable books.

Unexpected exceptions are handled with an HTTP 500 response.

This keeps the error-handling logic within the functional routing configuration, as required by the homework.

## Testing with Postman

After implementing the borrowing and returning workflows, I tested the APIs using Postman.

The following scenarios were tested successfully:

| Test Case | Expected Result | Status |
|---|---|---|
| Borrow an available book | Borrowing record created | Passed |
| Borrow the same book again | Conflict response | Passed |
| Return a borrowed book | Return timestamp updated | Passed |
| Borrow the returned book again | Borrowing succeeds | Passed |

The tests verified that the availability status and borrowing records were updated correctly in PostgreSQL.

## Learning Outcomes

Through this problem, I gained practical experience in:

- Building reactive applications using Spring WebFlux.
- Understanding functional routing with `RouterFunction` and `HandlerFunction`.
- Using `Mono` for asynchronous database operations.
- Integrating PostgreSQL using Spring Data R2DBC.
- Implementing reactive transaction management with `TransactionalOperator`.
- Using WebClient for communication between Spring Boot services.
- Handling HTTP errors using functional routing.
- Maintaining database consistency during borrowing and returning operations.
- Understanding how multiple reactive operations can be combined into a single transaction.

## Conclusion

Problem 5 helped me establish the foundation of a reactive Library Management System.

The main focus was on implementing borrowing and returning workflows while maintaining consistent book availability and borrowing records through reactive transactions.

I also gained a better understanding of functional routing, R2DBC, and reactive transaction management.

This foundation will be extended in Problem 6 with Server-Sent Events (SSE), external UserService validation, AuthorService integration, and retry mechanisms.
