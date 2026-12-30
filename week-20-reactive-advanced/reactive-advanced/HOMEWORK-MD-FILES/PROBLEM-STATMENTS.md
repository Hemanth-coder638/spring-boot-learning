# Homework for Spring WebFlux

## Problem 1 - Virtual Threads

You have a standard Spring MVC application with the following blocking controller:

```java
@GetMapping("/users/{id}")
public UserResponse getUser(@PathVariable Long id) {
    UserResponse user = userService.findById(id);
    OrderResponse order = orderService.findLatestOrder(id);
    return user.withLatestOrder(order);
}
```

### Tasks

- Enable virtual threads with a single config change.

---

## Problem 2 - Reactive REST API

Build a reactive REST API for a `Book` entity with the following fields:

- `id`
- `title`
- `author`
- `price`

### Tasks

1. Create the full annotation-based WebFlux controller with:
   - GET all
   - GET by ID
   - POST
   - PUT
   - DELETE

2. GET all must support an optional `?author=` query parameter to filter results.

3. If a book is not found by ID, return a proper `404` with a JSON error body, not an empty response.

4. Add a `/stream/books` endpoint that emits all books as a Server-Sent Event (SSE) stream.

5. Validate that:
   - Title and author are not blank.
   - Price is greater than zero.

   Return `400 Bad Request` with field-level error messages when validation fails.

---

## Problem 3 - R2DBC (Database Layer)

Extend Problem 2 with a real PostgreSQL database using R2DBC.

### Tasks

1. Write `schema.sql` for the `books` table with `created_at` and `updated_at` columns.
2. Create the `Book` entity with `@CreatedDate` and `@LastModifiedDate` and enable auditing.
3. Add a derived query method to find books by author.
4. Add a `@Query` method that finds all books where price is between a minimum and maximum value.
5. Make sure create checks for duplicate titles and returns a meaningful error if the title already exists.

---

## Problem 4 - WebClient (External Calls)

Your `BookService` needs to enrich each book response with author details fetched from a fictional external AuthorService running at:

`https://api.authorservice.com`

### Tasks

1. Configure a WebClient bean for AuthorService with:
   - 3-second response timeout.
   - 2-second connection timeout.

2. Create an `AuthorServiceClient` with a method:

   ```java
   Mono<AuthorDetails> getAuthorDetails(String authorName);
   ```

3. Handle `404` from AuthorService by returning a default `AuthorDetails` object with only the name populated instead of propagating the error.

4. Handle `5xx` from AuthorService by retrying up to 2 times with 300ms backoff before falling back to the default.

---

# Full Stack Reactive Project (Two Parts)

Build a reactive service called `LibraryService` that combines everything from this module.

This is a two-part problem:

- **Part One:** Build the foundation.
- **Part Two:** Add the reactive and resilience layer on top.

---

## Problem 5 - Library Service Foundation

Build the complete backend for a Library that manages `Book` records and tracks `BorrowRecord` when a user borrows a book.

### Database Schema

**books**

| Column | Description |
|---|---|
| `id` | Book ID |
| `title` | Book title |
| `author` | Book author |
| `price` | Book price |
| `available` | Boolean indicating book availability |
| `created_at` | Record creation timestamp |
| `updated_at` | Record update timestamp |

**borrow_records**

| Column | Description |
|---|---|
| `id` | Borrow record ID |
| `book_id` | Referenced book ID |
| `user_id` | User ID |
| `borrowed_at` | Borrowing timestamp |
| `returned_at` | Return timestamp (nullable) |

### Requirements

#### 1. Book CRUD Operations

Implement full CRUD for `Book` using the functional router model with:

- `BookRouter`
- `BookHandler`

#### 2. Borrow a Book

Create the following endpoint:

```http
POST /api/v1/books/{id}/borrow?userId={userId}
```

Requirements:

1. Check whether the book exists. Return `404 Not Found` if it does not.
2. Check whether `available` is `true`. Return `409 Conflict` with the message `"Book is not available"` if it is not.
3. Create a `BorrowRecord` and set `available = false` on the book in a single `@Transactional` reactive pipeline.

#### 3. Return a Book

Create the following endpoint:

```http
POST /api/v1/books/{id}/return?userId={userId}
```

Requirements:

1. Find the open borrow record for this book and user where `returned_at` is `null`.
2. Set `returned_at = now()` and set `available = true` on the book, again in a single transaction.

#### 4. Error Handling

- Handle all errors via `.onError()` on the router.
- Do not use `@ControllerAdvice`.

---

## Problem 6 - Reactive and Resilience Layer

Extend Part One with the following:

### 1. Available Books SSE Endpoint

Add a:

```http
GET /api/v1/books/stream
```

SSE endpoint that streams all currently available books from the database as a live feed.

### 2. UserService Validation Before Borrowing

Add a WebClient call to a fictional UserService at:

`https://api.userservice.com`

Validate that the user exists before allowing a borrow.

Requirements:

- If UserService returns `404`, return `400 Bad Request` with the message `"User does not exist"`.
- If UserService is down (`5xx`), allow the borrow to proceed anyway as a fallback so the library does not go offline because of a UserService outage.

### 3. Book Profile Endpoint Using Mono.zip()

Add a:

```http
GET /api/v1/books/{id}/profile
```

endpoint that:

- Uses `Mono.zip()` to fetch the book from the database and the author details from a fictional AuthorService simultaneously.
- Returns a combined `BookProfileResponse`.

### 4. AuthorService Retry

Add retry with:

- 2 attempts.
- 500ms backoff.

Apply this retry only to the AuthorService call.

---

# End of Spring WebFlux Homework
