# Reactive Book Service – Problem 3 (With R2DBC)
## Screen Recording of Coding Part

https://github.com/user-attachments/assets/95ba9cc6-2b46-4207-b89b-d7424cd3ac67

## Screen Recording of Output Part

https://github.com/user-attachments/assets/a582d061-f20a-4e62-8d86-29e7bce06771

## 1. Project View

In Problem 2, I developed a fully reactive REST API for managing books using Spring WebFlux. I used an in-memory collection to store book information.

However, in a real-world application, storing data in memory is not sufficient because all the data will be lost when the application restarts.

So, in Problem 3, I upgraded the application by integrating PostgreSQL using **Spring Data R2DBC**.

I maintained the reactive programming approach throughout the application. Instead of using traditional blocking JDBC operations, I used R2DBC to communicate with PostgreSQL reactively.

I also implemented reactive database auditing, custom repository queries, duplicate-title validation, and safe SQL initialization.

### Microservice Separation

I preserved my completed Problem 2 microservice:

`reactive-book-service-without-r2dbc`

For Problem 3, I created a separate microservice:

`reactive-book-service-with-r2dbc`

This separation allows me to compare the in-memory implementation with the PostgreSQL-backed implementation without modifying my completed Problem 2 application.

---

## 2. Implementation Plan

I followed these steps to complete Problem 3:

1. I preserved the existing Problem 2 microservice.
2. I created a separate Spring Boot microservice named `reactive-book-service-with-r2dbc`.
3. I added Spring Data R2DBC and the PostgreSQL R2DBC driver.
4. I configured the PostgreSQL database connection.
5. I created the `schema.sql` file to create the books table and insert initial records.
6. I created a `Book` entity to map Java objects with the PostgreSQL table.
7. I enabled reactive database auditing using `@EnableR2dbcAuditing`.
8. I created a repository by extending `ReactiveCrudRepository`.
9. I replaced the previous in-memory operations with reactive database operations.
10. I implemented an author-based derived query.
11. I implemented a custom price-range query using `@Query`.
12. I implemented duplicate-title validation.
13. I created a case-insensitive unique index to prevent duplicate book titles.
14. I handled repeated SQL initialization safely.
15. Finally, I tested the REST API and verified the database operations.

---

## 3. Technologies Used

| Technology | Purpose |
|---|---|
| Java | Application programming language |
| Spring Boot | Application development |
| Spring WebFlux | Reactive REST API |
| Project Reactor | Reactive types such as Mono and Flux |
| Spring Data R2DBC | Reactive database access |
| PostgreSQL | Relational database |
| PostgreSQL R2DBC Driver | Reactive PostgreSQL connectivity |
| Jakarta Bean Validation | Request validation |
| Lombok | Reducing boilerplate code, where used |

---

## 4. Application Architecture

I followed a layered architecture to maintain separation of responsibilities.

```text
             HTTP Client
                  |
                  v
            BookController
                  |
                  v
             BookService
                  |
                  v
            BookRepository
          (ReactiveCrudRepository)
                  |
                  v
              PostgreSQL
```

### Responsibilities

**BookController**

I used the controller to expose REST API endpoints and handle incoming HTTP requests.

**BookService**

I implemented the application business logic in the service layer. It communicates with the repository and performs operations such as duplicate-title validation.

**BookRepository**

I used the reactive repository to perform database operations without blocking the application thread.

**PostgreSQL**

I used PostgreSQL to persist book information instead of storing it in an in-memory collection.

---

## 5. PostgreSQL Database Configuration

I created a PostgreSQL database named:

`reactive_book_db`

I configured the R2DBC connection in `application.properties`.

```properties
spring.application.name=reactive-book-service-with-r2dbc
server.port=7066

spring.r2dbc.url=r2dbc:postgresql://localhost:5432/reactive_book_db
spring.r2dbc.username=postgres
spring.r2dbc.password=<database-password>

spring.sql.init.mode=always
spring.sql.init.schema-locations=classpath:schema.sql
```

### Important Properties

**spring.r2dbc.url**

I used this property to establish a reactive connection between my Spring Boot application and PostgreSQL.

**spring.r2dbc.username**

It specifies the PostgreSQL database username.

**spring.r2dbc.password**

It specifies the database password. I keep my actual password local and avoid committing sensitive credentials to GitHub.

**spring.sql.init.mode=always**

This property instructs Spring Boot to execute the SQL initialization scripts whenever the application starts.

**spring.sql.init.schema-locations**

I used this property to specify the location of my `schema.sql` file.

---

## 6. Database Table Creation – schema.sql

I created a `schema.sql` file inside the `src/main/resources` directory.

```sql
CREATE TABLE IF NOT EXISTS books (
    id BIGSERIAL PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    author VARCHAR(255) NOT NULL,
    price NUMERIC(10,2) NOT NULL CHECK (price > 0),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE UNIQUE INDEX IF NOT EXISTS uk_books_title
ON books(LOWER(title));
```

### Table Columns

| Column | Description |
|---|---|
| id | Primary key generated by PostgreSQL |
| title | Book title, which cannot be null |
| author | Author name, which cannot be null |
| price | Book price, which must be greater than zero |
| created_at | Timestamp when the record is created |
| updated_at | Timestamp when the record is last modified |

### Why Did I Use IF NOT EXISTS?

I used `CREATE TABLE IF NOT EXISTS` because my SQL initialization script runs every time the application starts.

Without this condition, PostgreSQL would throw an error if the `books` table already existed.

Similarly, I used `CREATE UNIQUE INDEX IF NOT EXISTS` to avoid trying to recreate an index that already exists.

However, these conditions only prevent errors during table and index creation. They do not automatically prevent duplicate records when SQL INSERT statements execute.

---

## 7. Understanding the Duplicate INSERT Problem

During implementation, I encountered an issue when restarting my application.

On the first startup:

1. PostgreSQL created the books table.
2. PostgreSQL created the unique index.
3. The initial book records were inserted successfully.

On the second startup:

1. The table already existed.
2. The unique index already existed.
3. Spring Boot executed `schema.sql` again.
4. The INSERT statements attempted to insert the same book titles.
5. PostgreSQL rejected the duplicate titles because of the unique index.

I received the following PostgreSQL error:

```text
SQLSTATE: 23505
duplicate key value violates unique constraint
```

### Why Did This Happen?

The reason was that my SQL initialization script was executing repeatedly, but my INSERT statements were not designed to handle existing records.

I solved this problem by using PostgreSQL's `ON CONFLICT` clause.

---

## 8. Case-Insensitive Unique Index

I created the following unique index:

```sql
CREATE UNIQUE INDEX IF NOT EXISTS uk_books_title
ON books(LOWER(title));
```

### Why Did I Use LOWER(title)?

Normally, PostgreSQL treats differently capitalized strings as different values when checking ordinary string uniqueness.

For example:

```text
Train to Pakistan
TRAIN TO PAKISTAN
train to pakistan
```

These values have different letter casing.

But I wanted my application to treat all three values as the same book title.

By using `LOWER(title)`, PostgreSQL compares the lowercase representation of the title.

Therefore, the unique index prevents duplicate titles even when their letter casing is different.

The database itself enforces this constraint, so duplicate titles cannot be inserted through another application or database client either.

---

## 9. Making Seed INSERT Statements Idempotent

I updated my seed INSERT statement by adding:

```sql
ON CONFLICT (LOWER(title)) DO NOTHING;
```

My complete INSERT statement is:

```sql
INSERT INTO books (title, author, price) VALUES
('Train to Pakistan', 'Khushwant Singh', 350.00),
('Malgudi Days', 'R. K. Narayan', 299.50),
('Midnight''s Children', 'Salman Rushdie', 599.00),
('A Suitable Boy', 'Vikram Seth', 899.00),
('The White Tiger', 'Aravind Adiga', 450.00),
('Gitanjali', 'Rabindranath Tagore', 249.00),
('Wings of Fire', 'A. P. J. Abdul Kalam', 325.00),
('The Palace of Illusions', 'Chitra Banerjee Divakaruni', 420.00),
('Five Point Someone', 'Chetan Bhagat', 275.00),
('The Immortals of Meluha', 'Amish Tripathi', 399.00),
('Interpreter of Maladies', 'Jhumpa Lahiri', 375.00),
('Clear Light of Day', 'Anita Desai', 360.00),
('Chokher Bali', 'Rabindranath Tagore', 280.00),
('The Guide', 'R. K. Narayan', 310.00)
ON CONFLICT (LOWER(title)) DO NOTHING;
```

### Understanding ON CONFLICT

`ON CONFLICT` tells PostgreSQL what to do when an INSERT operation violates the specified unique constraint or index.

In my implementation:

- `ON CONFLICT` detects a conflict with the specified unique index.
- `(LOWER(title))` identifies the case-insensitive title index.
- `DO NOTHING` tells PostgreSQL to skip inserting that conflicting row.

Now, whenever I restart my application, the existing seed records are not inserted again.

### Difference Between These Three SQL Statements

| SQL statement | Responsibility |
|---|---|
| `CREATE TABLE IF NOT EXISTS` | Prevents an error if the table already exists |
| `CREATE UNIQUE INDEX IF NOT EXISTS` | Creates the unique index only if it does not already exist |
| `ON CONFLICT (LOWER(title)) DO NOTHING` | Skips a seed INSERT when its title conflicts with the unique index |

An important point is that the unique index prevents duplicate titles, whereas `ON CONFLICT` tells PostgreSQL how to handle a conflicting INSERT.

This makes my seed INSERT operation repeatable for title conflicts.

---

## 10. Book Entity and Database Mapping

I created a `Book` entity to map my Java object with the PostgreSQL `books` table.

I used Spring Data R2DBC annotations to define the database mapping.

Important annotations:

**@Table("books")**

Maps my Java entity to the PostgreSQL `books` table.

**@Id**

Identifies the primary key of the entity.

**@CreatedDate**

Automatically maintains the creation timestamp through reactive auditing.

**@LastModifiedDate**

Automatically maintains the last-modified timestamp through reactive auditing.

**@Column("created_at")**

Maps the Java field to the database column `created_at`.

**@Column("updated_at")**

Maps the Java field to the database column `updated_at`.

### Why Did I Use Auditing?

I wanted PostgreSQL records to maintain their creation and modification timestamps automatically.

Instead of manually setting these values in every service operation, I used Spring Data R2DBC auditing.

---

## 11. Enabling Reactive Auditing

I created an R2DBC configuration class and enabled auditing using `@EnableR2dbcAuditing`.

```java
@Configuration
@EnableR2dbcAuditing
public class R2dbcConfig {
}
```

### How Does It Work?

When I save a new book, Spring Data auditing populates the creation timestamp.

When I update an existing book, auditing maintains its last-modified timestamp.

This reduces manual timestamp handling in my service layer.

---

## 12. Reactive Book Repository

In Problem 2, I used an in-memory collection to store book records.

In Problem 3, I replaced that approach with Spring Data R2DBC.

I created `BookRepository` by extending:

```java
ReactiveCrudRepository<Book, Long>
```

### What Is ReactiveCrudRepository?

`ReactiveCrudRepository` is an interface provided by Spring Data that supports reactive CRUD database operations.

It returns reactive types instead of blocking results.

Some important operations are:

| Method | Purpose |
|---|---|
| `findAll()` | Retrieves all books as a Flux |
| `findById(id)` | Retrieves one book as a Mono |
| `save(book)` | Saves or updates a book |
| `deleteById(id)` | Deletes a book using its ID |

### Why Did I Use It?

I used `ReactiveCrudRepository` because it allows me to perform database operations reactively.

It works with Project Reactor types such as `Mono` and `Flux`.

---

## 13. Derived Query – Filter Books by Author

I implemented an author-based filtering operation using a Spring Data derived query.

```java
Flux<Book> findByAuthorIgnoreCase(String author);
```

### Understanding the Method

**findBy**

Spring Data recognizes this as a query method.

**Author**

Specifies the entity property used for filtering.

**IgnoreCase**

Makes the comparison case-insensitive.

**Flux<Book>**

Returns multiple matching book records reactively.

For example, the following requests can return matching books:

```text
/api/v1/books?author=R. K. Narayan
/api/v1/books?author=r. k. narayan
```

I did not need to write a manual SQL query for this operation because Spring Data generates the query from the method name.

---

## 14. Custom Query – Filter Books by Price Range

I also implemented a custom database query to retrieve books within a specified price range.

```java
@Query("""
    SELECT * FROM books
    WHERE price BETWEEN :minPrice AND :maxPrice
    """)
Flux<Book> findBooksByPriceRange(
    @Param("minPrice") BigDecimal minPrice,
    @Param("maxPrice") BigDecimal maxPrice
);
```

### Understanding the Query

**@Query**

Allows me to write a custom SQL query inside my repository.

**BETWEEN**

Retrieves records whose prices fall within the specified range.

**:minPrice**

Represents the minimum price parameter.

**:maxPrice**

Represents the maximum price parameter.

**@Param**

Maps Java method parameters to named SQL query parameters.

**Flux<Book>**

Returns all matching books reactively.

One important point is that SQL `BETWEEN` includes both boundary values.

For example:

```text
minPrice = 200
maxPrice = 500
```

The query retrieves books priced from 200 to 500, including both 200 and 500.

---

## 15. Duplicate Book Title Validation

I implemented duplicate-title validation in the service layer.

Before saving a new book, I check whether a book with the same title already exists.

```java
bookRepository.existsByTitleIgnoreCase(title)
```

### How Does It Work?

1. I receive a new book request.
2. I extract its title.
3. I check whether the title already exists in PostgreSQL.
4. If the title exists, I return a `DuplicateBookException`.
5. If the title does not exist, I continue with the save operation.

I also created a global exception handler to return an appropriate HTTP response.

### HTTP 409 – Conflict

When a duplicate title is submitted, my application returns:

```text
409 Conflict
```

This status code indicates that the request conflicts with the current state of the resource.

### Why Do I Need Both Service Validation and a Unique Index?

The service-level existence check improves the application response by allowing me to return a meaningful duplicate-title error.

However, there is a possible race condition:

1. Two requests arrive at almost the same time.
2. Both requests check whether the title exists.
3. Both requests find that the title does not exist.
4. Both requests attempt to insert the same title.

This is why I also created the database-level unique index.

The unique index acts as the final safeguard against duplicate records, even when concurrent requests reach the database.

If the database rejects an insert because of a duplicate key, the application can map the resulting database exception to a meaningful duplicate-book response.

---

## 16. REST API Endpoints

I retained the REST API functionality from Problem 2 and connected it to PostgreSQL through the reactive repository.

| HTTP Method | Endpoint | Purpose |
|---|---|---|
| GET | `/api/v1/books` | Retrieve all books |
| GET | `/api/v1/books?author=R. K. Narayan` | Filter books by author |
| GET | `/api/v1/books/{id}` | Retrieve a book by ID |
| POST | `/api/v1/books` | Create a new book |
| PUT | `/api/v1/books/{id}` | Update an existing book |
| DELETE | `/api/v1/books/{id}` | Delete a book |
| GET | `/api/v1/books/price-range?minPrice=200&maxPrice=500` | Retrieve books within a price range |
| GET | `/api/v1/books/stream/books` | Stream books using Server-Sent Events |

### Reactive API Flow

```text
HTTP Request
     |
     v
BookController
     |
     v
BookService
     |
     v
BookRepository
     |
     v
PostgreSQL
     |
     v
Mono / Flux
     |
     v
HTTP Response
```

I kept the controller and service layers reactive by using `Mono` and `Flux` instead of blocking database operations.

I also used DTOs such as `BookResponse` to control the response structure returned by my API.

---

## 17. What I Learned from Problem 3

By completing this problem, I gained practical experience with the following concepts:

1. I learned how to integrate PostgreSQL with Spring WebFlux using Spring Data R2DBC.
2. I understood the difference between traditional blocking JDBC and reactive R2DBC database access.
3. I learned how to configure an R2DBC database connection.
4. I learned how to map Java entities to PostgreSQL tables.
5. I implemented reactive auditing using `@CreatedDate` and `@LastModifiedDate`.
6. I learned how to use `ReactiveCrudRepository` for reactive CRUD operations.
7. I implemented derived queries using Spring Data method naming conventions.
8. I learned how to write custom SQL queries using `@Query`.
9. I understood case-insensitive uniqueness using PostgreSQL expression indexes.
10. I learned how to handle duplicate records using `ON CONFLICT`.
11. I understood why repeated SQL initialization requires careful handling.
12. I implemented meaningful HTTP 409 Conflict responses for duplicate book titles.
13. I understood why database constraints are important for handling concurrent requests.
14. I maintained a fully reactive database access flow using `Mono` and `Flux`.

---

## 18. Project Status

**Problem 3 – R2DBC database integration implemented.**

I successfully moved my Book Service from in-memory storage to PostgreSQL using Spring Data R2DBC.

I retained my Problem 2 microservice separately and implemented the database-backed version in a new microservice.

I also implemented reactive repository operations, database auditing, custom queries, duplicate-title validation, and repeatable seed data initialization.

Through this problem, I gained practical experience in building a reactive Spring Boot application that communicates with a relational database without using traditional blocking JDBC operations.
