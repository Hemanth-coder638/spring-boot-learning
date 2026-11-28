# Reactive Exercises (Project Reactor Homeworks)
### Screenrecord of homeworks

https://github.com/user-attachments/assets/066a54da-dd29-4664-b158-3b00fbf0a5dd

These methods are small hands-on exercises I wrote to learn [Project Reactor]. They all live in the `exercises` package under `ReactiveExercises`. Because I implement `CommandLineRunner`, each `homeworkN()` method runs automatically when the Spring Boot app starts. In the diagram below, the app startup calls `run()`, which invokes homework1…9 in order, building reactive pipelines and then triggering them with `.subscribe()` or `.block()` to print results to the console.

```mermaid
graph TD
    A["Spring Boot Application Starts"] --> B["ReactiveExercises.run()"]

    B --> C1["Homework 1: Flux and Mono"]
    B --> C2["Homework 2: Subscribe Callbacks"]
    B --> C3["Homework 3: Lifecycle Hooks"]
    B --> C4["Homework 4: Map and Filter"]
    B --> C5["Homework 5: flatMap"]
    B --> C6["Homework 6: concat vs merge"]
    B --> C7["Homework 7: zip"]
    B --> C8["Homework 8: Error Handling"]
    B --> C9["Homework 9: Reactive Number Processor"]

    C1 --> OUT["Console Output"]
    C2 --> OUT
    C3 --> OUT
    C4 --> OUT
    C5 --> OUT
    C6 --> OUT
    C7 --> OUT
    C8 --> OUT
    C9 --> OUT
```
Below I briefly explain each exercise in first-person, describing what I did and why.

## Homework 1: Create Flux and Mono

- **Goal:** Create a `Flux<String>` of five fruit names and a `Mono<String>` of my favorite fruit, then subscribe to them and print each item.
- **Implementation:** I used `Flux.just("Apple", "Banana", "Mango", "Orange", "Grapes")` to make the stream of fruits, and `Mono.just("Mango")` for the single favorite fruit. Calling `.subscribe(...)` on each starts the pipeline and prints each element.
- **Behavior:** When I call `fruits.subscribe(fruit -> System.out.println(fruit))`, each fruit is emitted and printed. The `Mono` emits exactly one item. The console shows all fruit names under “Flux Output” and the single `Mango` under “Mono Output”. This demonstrates the basic use of Flux (many values) vs Mono (zero or one value).

## Homework 2: Subscribe with Callbacks

- **Goal:** Use the full `subscribe(onNext, onError, onComplete)` form on the same fruits `Flux`.
- **Implementation:** I reuse the fruits flux and do:
  ```java
  fruits.subscribe(
      fruit -> System.out.println("Received: " + fruit),   // onNext
      error -> System.out.println("Error: " + error.getMessage()),   // onError
      () -> System.out.println("All fruits received successfully")   // onComplete
  );
  ```
- **Behavior:** This prints each fruit as `"Received: Apple"`, etc. When the flux completes, the onComplete callback prints the final message. If an error occurred, the onError callback would run, but with a normal `Flux.just(...)` there is no error.

## Homework 3: Lifecycle Hooks

- **Goal:** Attach hooks to observe the stream lifecycle: `doOnSubscribe`, `doOnNext`, and `doOnComplete`.
- **Implementation:** Using the same fruits flux, I chained:
  ```java
  fruits
      .doOnSubscribe(sub -> System.out.println("Subscription started"))
      .doOnNext(fruit -> System.out.println("Processing fruit: " + fruit))
      .doOnComplete(() -> System.out.println("All fruits processed"))
      .subscribe(fruit -> System.out.println("Received: " + fruit));
  ```
- **Behavior:** This prints messages in order:
  1. “Subscription started” when the pipeline is subscribed.
  2. For each fruit: “Processing fruit: Apple” then “Received: Apple”, and so on.
  3. After all items: “All fruits processed”. 
This shows where I can peek into the stream at different stages. The final `subscribe()` still prints each fruit.

## Homework 4: `map()` and `filter()`

- **Goal:** Take numbers 1–10, square them, and keep only the even squares.
- **Implementation:** I created `Flux.just(1,2,…,10)`. Then:
  ```java
  numbers
      .map(n -> n * n)
      .filter(square -> square % 2 == 0)
      .subscribe(square -> System.out.println("Even square: " + square));
  ```
- **Behavior:** Each number is squared, yielding 1,4,9,…,100. The `filter` keeps only the even ones (4, 16, 36, 64, 100). The console prints those even squares. This demonstrates basic transformation (`map`) and filtering (`filter`) in a Flux.

## Homework 5: `flatMap()`

- **Goal:** For each name in `["Alice","Bob","Charlie"]`, emit two strings: the name itself and its length.
- **Implementation:** I did:
  ```java
  Flux.just("Alice", "Bob", "Charlie")
      .flatMap(name -> Flux.just(name, String.valueOf(name.length())))
      .subscribe(value -> System.out.println(value));
  ```
- **Behavior:** For each name, `flatMap` creates a small inner flux of two values. The output is:
  ```
  Alice
  5
  Bob
  3
  Charlie
  7
  ```
  Each name is followed by its length. This shows how `flatMap` can expand one element into multiple elements in the output stream.

## Homework 6: `concat()` vs `merge()`

- **Goal:** Compare sequential vs. interleaved combination of two delayed fluxes. 
  - *Flux1:* 1,2,3 (500ms between each).  
  - *Flux2:* 10,20,30 (300ms between each).
- **Implementation:** 
  1. **Concat:** I call `Flux.concat(flux1, flux2)`. This subscribes to `flux1` fully first, then to `flux2`. I use `.doOnNext(x -> System.out.println("Concat: " + x))` to print each number. Finally, I use `.blockLast()` just to wait until all elements are printed (this blocking is only for the console demo; normally I would not block in a real reactive flow).
  2. **Merge:** I recreate the same two fluxes (because after concat they’ve completed). Then `Flux.merge(flux1, flux2)`. This subscribes to both at once and interleaves values as they arrive, based on timing. I again use `.doOnNext(...)` and `.blockLast()`.
- **Behavior:** In **concat**, the output is `1, 2, 3` then `10, 20, 30` in order. In **merge**, the output is interleaved by time (for example: `10, 1, 20, 30, 2, 3`), because Flux2’s faster emission (300ms) can show values before Flux1’s slower (500ms) values complete. Using `blockLast()` here is only to keep the program running until outputs finish; in a real WebFlux application, I would let the reactive pipeline finish without blocking. The need to recreate the fluxes before `merge` is because once a Flux has been subscribed and completed, it cannot emit again.

## Homework 7: `zip()`

- **Goal:** Combine two streams by position. One stream has names, the other has scores.
- **Implementation:** I used:
  ```java
  Flux.zip(Flux.just("Alice","Bob","Charlie"), Flux.just(85,92,78))
      .map(tuple -> tuple.getT1() + " scored " + tuple.getT2())
      .subscribe(System.out::println);
  ```
- **Behavior:** `zip` pairs up elements from each Flux by index. The output is:
  ```
  Alice scored 85
  Bob scored 92
  Charlie scored 78
  ```
  No output appears after Charlie because both sources have three elements. This demonstrates zipping multiple streams together.

## Homework 8: Error Handling

- **Goal:** Show how different error operators work. I throw an exception on `"banana"`.
- **Implementation:** Starting from `Flux.just("apple","banana","cherry")`, I do:
  - **onErrorReturn:**  
    ```java
    fruits.map(fruit -> {
        if (fruit.equals("banana")) throw new RuntimeException("Banana error");
        return fruit;
    })
    .onErrorReturn("Default Fruit")
    .subscribe(System.out::println);
    ```
    This replaces the error with a single value `"Default Fruit"` and completes.
  - **onErrorResume:**  
    ```java
    fruits.map(...same exception logic...)
           .onErrorResume(error -> Flux.just("Mango","Orange"))
           .subscribe(System.out::println);
    ```
    This switches to a fallback Flux (`Mango, Orange`) when the error occurs.
  - **onErrorMap:**  
    ```java
    fruits.map(...same exception logic...)
           .onErrorMap(error -> new FruitException("Fruit processing failed", error))
           .subscribe(
               System.out::println,
               err -> System.out.println("Custom Error: " + err.getMessage())
           );
    ```
    This transforms the exception into my custom `FruitException`. I then handle it in the `subscribe` error callback.
- **Behavior:** In all cases, once `"banana"` causes an error, `"cherry"` is never printed, because the sequence terminated on error. The outputs are:
  - **onErrorReturn:** prints `apple` then `Default Fruit`.
  - **onErrorResume:** prints `apple`, then switches to `Mango`, `Orange`.
  - **onErrorMap:** prints `apple`, then the `Custom Error: Fruit processing failed` message (and does not print cherry).
  
This demonstrates how to recover from or handle errors in a reactive stream.

## Homework 9: Reactive Number Processor

- **Goal:** Build a complex pipeline step-by-step:
  1. Start with `Flux.range(1, 20)`.  
  2. Filter only even numbers.  
  3. Multiply each by 10.  
  4. Use `flatMap` with `Mono.delay(100ms)` to simulate async work.  
  5. Skip the first two results.  
  6. Collect the rest into a `List` with `collectList()`.  
  7. If an error occurs, recover with `onErrorReturn(List.of(999))`.  
  8. Use hooks to print start, each element, and completion.
- **Implementation:** I chained:
  ```java
  Flux.range(1,20)
      .filter(n -> n % 2 == 0)
      .map(n -> n * 10)
      .flatMap(n -> Mono.delay(Duration.ofMillis(100)).map(x -> n))
      .skip(2)
      .collectList()
      .onErrorReturn(List.of(999))
      .doOnSubscribe(sub -> System.out.println("Number processing started"))
      .doOnNext(list -> System.out.println("Final Result: " + list))
      .doOnSuccess(list -> System.out.println("Number processing completed"))
      .block();  // block() to get the List immediately for this demo
  ```
- **Behavior:** The pipeline processes even numbers (2,4,…,20), multiplies by 10 (20,40,…,200). The `flatMap` with `Mono.delay` simulates asynchronous delay for each. Then `.skip(2)` drops the first two results (20 and 40). The rest are collected into a `List`. Assuming no errors, the final list printed is `[60, 80, 100, 120, 140, 160, 180, 200]`. The `doOnSubscribe` and `doOnSuccess` log the start and completion, and `doOnNext` logs the final list. I use `.block()` here because I want to block and print the result in this demo code; in real reactive services I would return a `Mono<List<Integer>>` instead of blocking.

**Note on Blocking:** In exercises 6 and 9, I used `.blockLast()` or `.block()` to make the command-line demo wait for the pipeline to finish so the program doesn’t exit immediately. In a typical WebFlux application, I would avoid blocking altogether and let the framework handle subscription and response writing. These blocks are only for console demonstration.

Each exercise above shows a specific Reactor operator or pattern. By running the Spring Boot app, all these examples execute in order and print their outputs to the console as shown in the exercise code.

