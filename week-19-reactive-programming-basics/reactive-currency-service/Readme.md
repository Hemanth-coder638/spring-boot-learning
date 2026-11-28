# Reactive Currency Service
### Screenrecord of working reactive_currency_service

https://github.com/user-attachments/assets/0765b68a-2b0e-4db7-9ed0-74229a461cb8

I built a **Reactive Currency Conversion Service** using Spring WebFlux and R2DBC to demonstrate modern reactive programming techniques in a REST API. The service fetches exchange rates from an external API (Frankfurter), calculates converted amounts, and stores conversion history in a PostgreSQL database. This README explains reactive programming concepts and shows how my application is architected and implemented.

## Introduction to Reactive Programming

**Reactive programming** is a programming paradigm for building **asynchronous, non-blocking, event-driven** systems that can scale under high load. Its goal is to make applications more **responsive**, **resilient**, and **elastic** by using asynchronous data streams and backpressure. In a reactive system, components communicate by passing messages (often asynchronously), which allows parts of the system to remain loosely coupled and to handle failures gracefully.

- **Responsiveness:** The system responds to requests in a timely manner. For example, even if one part is slow or fails, the overall system can still respond to other requests quickly.
- **Resilience:** The system stays up and running under failure conditions. It isolates failures to prevent cascading, often by using replication and isolation.
- **Elasticity:** The system can scale up or down with the workload. It can efficiently use available resources during peak loads and shrink during idle times.
- **Message-Driven:** Components communicate via asynchronous messaging (such as event streams), which decouples senders and receivers and naturally supports backpressure.

These principles come from the **Reactive Manifesto** and guide the design of modern reactive systems.  

**Reactive Streams** is a specification that formalizes asynchronous stream processing with backpressure. The core interfaces are **Publisher**, **Subscriber**, **Subscription**, and **Processor**. Spring’s Project Reactor implements these interfaces. Two key types in Reactor are **Mono** (a publisher of 0–1 item) and **Flux** (a publisher of 0–N items).

- **Mono:** Represents an asynchronous computation that will yield either a single value or no value (empty). Example: an HTTP request that returns a single response object.
- **Flux:** Represents an asynchronous sequence of 0 or more items. Example: streaming results from a database query that returns multiple rows.

In this project, I use **Mono** for endpoints or operations that produce a single result (such as converting one currency amount) and **Flux** when multiple items could be returned (for example, if I had an endpoint to list all conversion history records, that would return a `Flux<CurrencyHistory>`). The WebFlux framework automatically subscribes to these Monos/Fluxes when handling HTTP requests, so I don’t call `.block()` or manually subscribe in my code. This ensures the I/O remains non-blocking.

### Why Reactive vs Blocking?

Traditional (blocking) frameworks like Spring MVC assume each request is handled by a dedicated thread that may block on I/O (database or web calls). Under high concurrency, blocked threads become a bottleneck. Reactive programming avoids this by using non-blocking drivers and callbacks, so threads are not idly waiting. This can improve throughput and resource utilization for I/O-bound services.  

That said, reactive programming is most beneficial for applications with **a lot of I/O or many concurrent requests**. It comes with trade-offs: it adds complexity, and if misused (for example, by calling blocking code inside a reactive pipeline), it can degrade performance. In CPU-bound tasks, reactive does not make computations themselves faster. The key point is that with reactive code, a thread is free to do other work while awaiting I/O results, whereas in a blocking approach the thread would simply wait. In my service, I avoided any blocking calls in the reactive pipelines to ensure I fully leverage non-blocking I/O.

## Architecture Overview

I structured the application in layers using Spring WebFlux, Reactor, and R2DBC. The high-level flow is:

1. **HTTP Client/Browser:** Calls the REST API endpoints.
2. **WebFlux Controller:** Receives requests and returns `Mono` or `Flux` responses.
3. **CurrencyService:** Contains business logic and orchestrates calls between components.
4. **CurrencyClient (WebClient):** Makes non-blocking HTTP calls to the external Frankfurter API.
5. **CurrencyRepository (R2DBC):** Performs non-blocking database operations to PostgreSQL.
6. **Frankfurter API:** External service that provides exchange rates.
7. **PostgreSQL Database:** Stores conversion history.

The following diagram shows the request flow and where reactive/non-blocking boundaries are. 

```mermaid
graph LR
    A["Browser / Client"] -->|"HTTP POST /api/currency/convert"| B["WebFlux Controller"]

    B -->|"Mono ConvertResponse"| C["CurrencyService"]

    C -->|"Mono BigDecimal"| D["CurrencyClient (WebClient)"]

    D -->|"HTTP GET /latest"| E["Frankfurter API"]

    C -->|"Mono CurrencyHistory"| F["CurrencyRepository (R2DBC)"]

    F -->|"SQL INSERT"| G[("PostgreSQL Database")]

    C -->|"Mono ConvertResponse"| B

    B -->|"HTTP 200 JSON"| A
```

- **Browser/Client:** Initiates requests (e.g. using curl or Postman).
- **WebFlux Controller:** Defines REST endpoints (e.g. `POST /api/currency/convert`, `GET /api/currency/currencies`) and returns reactive types (`Mono`/`Flux`).
- **CurrencyService:** Orchestrates the logic. It receives data from the controller, decides whether it needs to fetch a rate or use 1:1, computes converted amount, and saves history.
- **CurrencyClient:** A Spring `@Component` that uses `WebClient` to call the Frankfurter API. All HTTP calls here are asynchronous and return `Mono`.
- **CurrencyRepository:** A Spring Data R2DBC repository. Calls like `save()` or `findAll()` return `Mono<T>` or `Flux<T>` respectively, without blocking.
- **Frankfurter API:** The external currency exchange service. For example, it provides endpoints `/latest?base=USD&symbols=INR` for latest exchange rates.
- **PostgreSQL DB:** Stores the table `currency_history`. The R2DBC driver issues SQL asynchronously.

## Reactive Flow in the Application

Here is how a typical currency conversion request is processed in reactive style:

1. **Client Request:** The client sends a JSON request to `POST /api/currency/convert`, for example:
   ```json
   {
     "fromCurrency": "USD",
     "toCurrency": "INR",
     "amount": 100
   }
   ```
   
2. **Controller:** A WebFlux controller method receives this request and calls the service. The controller returns a `Mono<ConvertResponse>` (which is a reactive publisher).

3. **CurrencyService:** Inside `convertCurrency(request)`:
   - I read the source and target currency codes and amount.
   - If the currencies are the same, I create `exchangeRateMono = Mono.just(BigDecimal.ONE)`.
   - Otherwise, I call `currencyClient.getExchangeRate(fromCurrency, toCurrency)` which returns `Mono<BigDecimal>`.
   - I then use `exchangeRateMono.flatMap(exchangeRate -> { ... })` to process the rate:
     - Inside the `flatMap`, I compute `convertedAmount = amount * exchangeRate`.
     - I create a `CurrencyHistory` object with the original and converted values and current timestamp.
     - I call `currencyRepository.save(history)`. Because I’m using R2DBC, `save()` returns a `Mono<CurrencyHistory>` immediately (no blocking).
     - I then `map` the saved entity to a `ConvertResponse` DTO with the fields `fromCurrency`, `toCurrency`, `amount`, `convertedAmount`.
   - The result of `flatMap(... .save().map(...))` is still a `Mono<ConvertResponse>` that represents the whole pipeline.

4. **CurrencyClient:** The method `getExchangeRate(from, to)` uses Spring’s `WebClient`:
   - It sends a GET request to the Frankfurter API endpoint `/latest?base={from}&symbols={to}`.
   - It calls `.retrieve().bodyToMono(ExchangeRateResponse.class)` to deserialize the JSON body into an `ExchangeRateResponse` object, wrapped in a `Mono<ExchangeRateResponse>`.
   - I then `.map(response -> response.getRates().get(toCurrency))` to extract the rate (a `BigDecimal`) from the response map. That returns `Mono<BigDecimal>`.
   - I also include error handling: if the HTTP status is 400 or 404, I turn it into a `CurrencyNotFoundException`. If the JSON has no rate for the target currency (e.g. unsupported code), I throw the same exception inside the `map`.
   - The `Mono<BigDecimal>` is then returned to the service.

5. **Repository:** When `currencyRepository.save(history)` is called:
   - Under the hood, Spring Data R2DBC sends an `INSERT` query asynchronously. It immediately returns a `Mono<CurrencyHistory>` which will be populated with the saved entity once the database operation completes.
   - R2DBC uses a reactive Postgres driver, so the thread is free while the database is writing. Once done, the `Mono` emits the saved object.

6. **Response:** The `Mono<ConvertResponse>` flows back to the controller, which writes the JSON to the HTTP response when the data arrives. For example:
   ```json
   {
     "fromCurrency": "USD",
     "toCurrency": "INR",
     "amount": 100,
     "convertedAmount": 8235.50
   }
   ```

Throughout this flow, **no thread is blocked waiting for I/O**. Each step returns a `Mono` that Spring WebFlux subscribes to, handling the eventual results asynchronously.

The second endpoint `GET /api/currency/currencies` is simpler: it calls `currencyService.getAvailableCurrencies()`, which delegates to `currencyClient.getAvailableCurrencies()`. That method sends `GET /currencies` to Frankfurter and returns a `Mono<Map<String,String>>` containing all supported currency codes and names. For example:
```json
{
  "INR": "Indian Rupee",
  "JPY": "Japanese Yen",
  "USD": "United States Dollar",
  ...
}
```

### Mono vs Flux in This Project

- **Mono\<BigDecimal\>:** Used by `getExchangeRate()`. Only one exchange rate is emitted (or an error).
- **Mono\<CurrencyHistory\>:** Returned by `repository.save()`. Only the saved record is emitted.
- **Mono\<ConvertResponse\>:** Returned by `convertCurrency()`. A single response object is produced.
- **Mono\<Map<String,String>\>:** Returned by `getAvailableCurrencies()`. A single map of currencies.
- **Flux\<CurrencyHistory\>:** If I had an endpoint to list all history records (for example, a `getAllHistory()` method), `currencyRepository.findAll()` would return a `Flux<CurrencyHistory>`. That Flux could emit multiple history entries one by one.

A key concept is **publisher declaration vs execution**. For example:
```java
Flux<String> fruits = Flux.just("Apple", "Banana");
```
This just declares a Flux. It does nothing until I subscribe:
```java
fruits.subscribe(System.out::println);
```
When a client calls the REST API, WebFlux effectively subscribes to the returned `Mono`/`Flux` on my behalf. This triggers the whole chain of operations (HTTP calls, DB calls, etc).

## Implementation Details

Below are some notable code snippets (simplified) to illustrate how my components work:

**CurrencyService (business logic)**  
```java
@Service
public class CurrencyService {
    private final CurrencyClient currencyClient;
    private final CurrencyRepository currencyRepository;

    public CurrencyService(CurrencyClient currencyClient, CurrencyRepository currencyRepository) {
        this.currencyClient = currencyClient;
        this.currencyRepository = currencyRepository;
    }

    public Mono<ConvertResponse> convertCurrency(ConvertRequest request) {
        String from = request.getFromCurrency().toUpperCase();
        String to   = request.getToCurrency().toUpperCase();
        BigDecimal amount = request.getAmount();

        Mono<BigDecimal> rateMono;
        if (from.equals(to)) {
            rateMono = Mono.just(BigDecimal.ONE);
        } else {
            rateMono = currencyClient.getExchangeRate(from, to);
        }

        return rateMono.flatMap(rate -> {
            BigDecimal converted = amount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
            CurrencyHistory history = new CurrencyHistory(from, to, amount, converted);
            history.setCreatedAt(LocalDateTime.now());
            return currencyRepository.save(history)
                   .map(saved -> new ConvertResponse(
                       saved.getFromCurrency(),
                       saved.getToCurrency(),
                       saved.getAmount(),
                       saved.getConvertedAmount()
                   ));
        });
    }

    public Mono<Map<String,String>> getAvailableCurrencies() {
        return currencyClient.getAvailableCurrencies();
    }
}
```
- **CurrencyService:** I orchestrate the flow. I never block; I always work with Monos. The final `Mono<ConvertResponse>` includes calculating the rate, multiplying, saving to DB, and mapping to the response.
- I store each conversion in the `currency_history` table via R2DBC. 

**CurrencyClient (external API calls)**  
```java
@Component
public class CurrencyClient {
    private final WebClient webClient;

    public CurrencyClient(WebClient webClient) {
        this.webClient = webClient;
    }

    public Mono<BigDecimal> getExchangeRate(String from, String to) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/latest")
                        .queryParam("base", from)
                        .queryParam("symbols", to)
                        .build())
                .retrieve()
                .onStatus(status -> status.value() == 400 || status.value() == 404,
                          resp -> resp.releaseBody()
                                     .then(Mono.error(new CurrencyNotFoundException(
                                         "Unsupported currency code: " + from + " to " + to))))
                .bodyToMono(ExchangeRateResponse.class)
                .map(resp -> {
                    BigDecimal rate = resp.getRates().get(to);
                    if (rate == null) {
                        throw new CurrencyNotFoundException("Exchange rate not available for: " + to);
                    }
                    return rate;
                });
    }

    public Mono<Map<String, String>> getAvailableCurrencies() {
        return webClient.get()
                .uri("/currencies")
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<Map<String, String>>() {});
    }

    // Helper class for deserializing the API response
    public static class ExchangeRateResponse {
        private Map<String, BigDecimal> rates;
        public Map<String, BigDecimal> getRates() { return rates; }
        public void setRates(Map<String, BigDecimal> rates) { this.rates = rates; }
    }
}
```
- **CurrencyClient:** Uses Spring’s `WebClient` for non-blocking HTTP calls. For example, `.bodyToMono(ExchangeRateResponse.class)` converts the JSON response into a `Mono<ExchangeRateResponse>`. Then I use `.map()` to pull out the specific rate. Any HTTP error or missing rate is turned into a `CurrencyNotFoundException`.
- **Error handling:** If Frankfurter returns HTTP 400/404 (e.g. invalid currency code), I handle it with `.onStatus(...)` to return a `Mono.error`. The WebFlux framework will translate that exception into a 4xx error response automatically.

**Data Flow Summary:**  
- `Controller` → calls `CurrencyService`.  
- `CurrencyService` → may call `CurrencyClient.getExchangeRate()` → returns `Mono<BigDecimal>`.  
- After obtaining the rate, `CurrencyService` → calls `currencyRepository.save(...)` → returns `Mono<CurrencyHistory>`.  
- Each `Mono` or `Flux` represents a lazy pipeline. The framework subscribes to it on demand.

## R2DBC vs JDBC

This project uses **Spring Data R2DBC** (Reactive Relational Database Connectivity) for PostgreSQL. In traditional JDBC, a query like `save()` would block the calling thread until the DB operation completes. In R2DBC, `save()` returns immediately with a `Mono` that will signal completion later. Under the hood, R2DBC uses a reactive driver that sends the SQL and waits for the result without blocking the thread. 

- For example, `currencyRepository.save(history)` does not block. It immediately gives me a `Mono<CurrencyHistory>`. When the DB insert finishes, that Mono emits the saved entity.
- In contrast, a JDBC call would hold the thread until completion. If I tried to use JDBC in a WebFlux app, it would block the Reactor event-loop threads and degrade scalability.
- With R2DBC, while the database is processing, the thread can be reused for other tasks. This is especially beneficial under high load with many concurrent DB calls.
- Spring WebFlux automatically subscribes to the R2DBC `Mono`/`Flux` when sending HTTP responses. This means the framework will write to the HTTP response only after the DB operation completes and the `Mono` emits.
- However, R2DBC is newer and not all JDBC features exist. Also, reactive systems require discipline: **I must never insert a blocking call** (like `Thread.sleep` or JDBC) into a reactive chain, or I risk blocking the event loop.

## Project Structure

- **Controller:** Handles REST endpoints under `/api/currency`.
  - `POST /convert` → `convertCurrency(...)`
  - `GET /currencies` → `getAvailableCurrencies()`
- **Service:** (`CurrencyService`) Contains the core business logic as shown above.
- **Client:** (`CurrencyClient`) Integrates with the external Frankfurter API via non-blocking WebClient.
- **Repository:** (`CurrencyRepository`) Extends `ReactiveCrudRepository<CurrencyHistory, Long>` to perform DB operations reactively.
- **Model/DTO:**
  - `CurrencyHistory` (entity mapped to `currency_history` table).
  - `ConvertRequest` (request DTO with `fromCurrency`, `toCurrency`, `amount`).
  - `ConvertResponse` (response DTO with the conversion result).
- **Configuration:** Application properties define R2DBC URL, credentials, and server port (7080). By default, `spring.sql.init.mode=always` ensures the `schema.sql` file is run at startup to create the table.

## Running the Application

1. **Prerequisites:** Java 17+, Maven, and Docker for the database.  
2. **Start PostgreSQL:** I run a Docker container with Postgres 18. For example:
   ```bash
   docker run -d --name postgres18 \
     -e POSTGRES_USER=postgres \
     -e POSTGRES_PASSWORD=7878 \
     -e POSTGRES_DB=postgres \
     -p 5432:5432 \
     -v postgres18_data:/var/lib/postgresql \
     postgres:18.7
   ```
3. **Timezone:** Ensure the database timezone is set to a valid Zone (`Asia/Kolkata` rather than `Asia/Calcutta`) if necessary. (This was an issue during setup.)
4. **Build & Run:** In the project directory, run `mvn spring-boot:run` or start from your IDE. The app listens on port **7080**.
5. **Endpoints:**
   - `GET http://localhost:7080/api/currency/currencies`  
     Returns a JSON map of currency codes to their names.
   - `POST http://localhost:7080/api/currency/convert`  
     Body example:
     ```json
     {
       "fromCurrency": "USD",
       "toCurrency": "INR",
       "amount": 100
     }
     ```
     Returns JSON with the converted amount. If an invalid currency code is given, it returns a 400 error with a message.

## Example Requests

- **Get supported currencies:**
  ```
  GET http://localhost:7080/api/currency/currencies
  ```
  **Response:**
  ```json
  {
    "USD": "United States Dollar",
    "INR": "Indian Rupee",
    "JPY": "Japanese Yen",
    ...
  }
  ```

- **Convert currency:**
  ```
  POST http://localhost:7080/api/currency/convert
  Content-Type: application/json

  {
    "fromCurrency": "USD",
    "toCurrency": "EUR",
    "amount": 50
  }
  ```
  **Response:**
  ```json
  {
    "fromCurrency": "USD",
    "toCurrency": "EUR",
    "amount": 50,
    "convertedAmount": 46.23
  }
  ```

## Advantages and Limitations

- **Advantages:** The service is non-blocking and can handle many concurrent requests efficiently. Using WebClient and R2DBC ensures threads aren’t wasted waiting on the external API or database. The code clearly separates concerns (controller, service, client, repository).
- **Use Cases:** Reactive design is useful for APIs that perform many I/O operations (database, web calls) and need high throughput and scalability.
- **Limitations:** Reactive code can be harder to read and debug. The ecosystem (R2DBC drivers, libraries) is still maturing. For simple use-cases or CPU-bound work, the benefits are smaller.

By building this **Reactive Currency Service**, I demonstrated how to use Spring WebFlux, Project Reactor (`Mono`/`Flux`), and Spring Data R2DBC to create a fully non-blocking application that integrates with external APIs and a database in an end-to-end reactive way. This approach keeps the application responsive and efficient under load, adhering to reactive principles.
