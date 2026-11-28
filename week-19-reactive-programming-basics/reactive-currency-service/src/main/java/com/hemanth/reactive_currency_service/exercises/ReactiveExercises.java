package com.hemanth.reactive_currency_service.exercises;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Component
public class ReactiveExercises implements CommandLineRunner {
    @Override
    public void run(String... args){
        homework1();
        homework2();
        homework3();
        homework4();
        homework5();
        homework6();
        homework7();
        homework8();
        homework9();
    }
    public void homework1(){
     //1. Create Your First Flux and Mono
     //Create a Flux<String> with 5 fruit names and a Mono<String> with your favorite fruit.
     //Subscribe to both and print the items.
        System.out.println("\n===========HOMEWORK1================");
        //creating a flux with five fruit names
        Flux<String> fruits=Flux.just("Apple","Banana","Mango","Orange","Grapes");
        //creating a mono with my favourite fruit
        Mono<String> favouriteFruit = Mono.just("Mango");
        //Subscribing to Flux and printing each fruit
        System.out.println("\nFlux Output:");
        fruits.subscribe(fruit-> System.out.println(fruit));
        //Subscribing to Mono and printing the fruit
        System.out.println("\nMono Output:");
        favouriteFruit.subscribe(fruit-> System.out.println(fruit));
    }

    public void homework2(){
        //2. Full Subscribe with Callbacks
        //Use the fruits Flux and subscribe using the full version:
        //onNext , onError , and onComplete handlers.
        System.out.println("\n==============HOMEWORK2=================");
        //creating a flux with five fruit names
        Flux<String> fruits=Flux.just("Apple","Banana","Mango","Orange","Grapes");
        //Subscribing with onNext,OnError and onComplete
        fruits.subscribe(fruit-> System.out.println("Received: "+fruit)
                ,error-> System.out.println("Error: "+error.getMessage())
                ,()-> System.out.println("All fruits received successfully"));
    }

     public void homework3(){
         //3. Lifecycle Hooks
         //Using the same fruits Flux, add these hooks in order:
         //doOnSubscribe
         //doOnNext
         //doOnComplete (or doFinally )
         System.out.println("\n====================HOMEWORK3====================");
         //creating a flux with five fruit names
         Flux<String> fruits=Flux.just("Apple","Banana","Mango","Orange","Grapes");
         //Adding lifecycle hooks to understand the execution order
         fruits.doOnSubscribe(subscription -> System.out.println("Subscription started"))
                 .doOnNext(fruit-> System.out.println("Processing fruit: "+fruit))
                 .doOnComplete(()-> System.out.println("All fruits Processed"))
                 .subscribe(fruit-> System.out.println("Received: "+fruit));
     }

     public void homework4(){
         /*4. Map & Filter
         Given Flux.just(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
         Use map() to get square of each number
         Use filter() to keep only even squares
         Print the result*/
         System.out.println("\n==============HOMEWORK4================");
         //Creating a flux with numbers from 1 to 10
         Flux<Integer> numbers=Flux.just(1,2,3,4,5,6,7,8,9,10);
         //Finding the square of each number and keeping only even squares
         numbers.map(number->number*number)
                 .filter(square->square%2==0)
                 .subscribe(square-> System.out.println("Even square: "+square));
     }

     public void homework5(){
         /*5. flatMap()
         Create a Flux of names: ["Alice", "Bob", "Charlie"]
         For each name, use flatMap() to return a new Flux that emits the name and its
         length (2 items per name).
                 Example output: Alice, 5, Bob, 3, ...*/
         System.out.println("\n===============HOMEWORK5===============");
         //Creating a Flux with three names
         Flux<String> names=Flux.just("Alice","Bob","Charlie");
         //Using flatMap() to return two values for every name
         names.flatMap(name->Flux.just(name,String.valueOf(name.length())))
                 .subscribe(value-> System.out.println(value));
     }
     public void homework6(){
         /*6. concat() vs merge()
         Create two Fluxes:
         Flux1 : 1, 2, 3 (with 500ms delay between items)
         Flux2 : 10, 20, 30 (with 300ms delay)
         a) Combine them using concat()
         b) Combine them using merge()*/
         System.out.println("\n===============HOMEWORK6====================");
         //Creating the first flux with a delay of 500 milliseconds
         Flux<Integer> flux1=Flux.just(1,2,3)
                 .delayElements(Duration.ofMillis(500));
         //Creating the Second flux with a delay of 300 milliseconds
         Flux<Integer> flux2=Flux.just(10,20,30)
                 .delayElements(Duration.ofMillis(300));
         //concat() subscribes to the second flux after the first completes
         System.out.println("\nConcat output:");
         Flux.concat(flux1,flux2)
                 .doOnNext(number-> System.out.println("Concat: "+number))
                 .blockLast();
         //Creating new Fluxes because the previous publishers have completed
         Flux<Integer> firstFlux=Flux.just(1,2,3)
                 .delayElements(Duration.ofMillis(500));
         Flux<Integer> secondFlux=Flux.just(10,20,30)
                 .delayElements(Duration.ofMillis(300));
         //merge() subscribes to both Fluxes and combines their emissions
         System.out.println("\nMerge Output:");
         Flux.merge(firstFlux,secondFlux)
                 .doOnNext(number-> System.out.println("Merge: "+number))
                 .blockLast();
    }
    public void homework7(){
        /*7. zip()
        Create:
        names = Flux.just("Alice", "Bob", "Charlie")
        scores = Flux.just(85, 92, 78)
        Use zip() to create a combined output like: "Alice scored 85"*/
        System.out.println("\n===========HOMEWORK7==================");
        //Creating a Flux with student names
        Flux<String> names=Flux.just("Alice","Bob","Charlie");
        //Creating a Flux with their scores
        Flux<Integer> scores=Flux.just(85,92,78);
        //Combining names and scores based on their positions
        Flux.zip(names,scores).map(data->data.getT1()+"scored "+data.getT2())
                .subscribe(result-> System.out.println(result));
    }
    public void homework8(){
        /*8. Error Handling Operators
        Create a Flux: Flux.just("apple", "banana", "cherry")
        Inside map() , throw a RuntimeException when the item is "banana" .
                Solve using:
        onErrorReturn("Default Fruit")
        onErrorResume() → return a fallback Flux with 2 fruits
        onErrorMap() → convert to a custom FruitException*/
        System.out.println("===============HOMEWORK8==================");
        //Creating a Flux that throws an error when banana is received
        Flux<String> fruits=Flux.just("apple","banana","cherry");
        //Handling the error by returning a default value
        System.out.println("\nonErrorReturn Output:");
        fruits.map(fruit->{
            if(fruit.equals("banana")){
                throw new RuntimeException("Banana caused an error");
            }
            return fruit;
        })
                .onErrorReturn("Default Fruit")
                .subscribe(System.out::println);
        //Handling the error by switching to another Flux
        System.out.println("\nonErrorResume Output:");
        fruits.map(fruit->{
            if(fruit.equals("banana")){
                throw new RuntimeException("Banana caused an error");
            }
            return fruit;
        })
                .onErrorResume(error->Flux.just("Mango","Orange"))
                .subscribe(System.out::println);
        //Converting the original error into out custom exception
        System.out.println("\nonErrorMap Output:");
        fruits.map(fruit->{
            if(fruit.equals("banana")){
                throw new RuntimeException("Banana caused an error");
            }
            return fruit;
        })
                .onErrorMap(error->new FruitException("Fruit processing failed",error))
                .subscribe(System.out::println,error-> System.out.println("Custom Error: "+error.getMessage()));

    }
    public void homework9(){
        /*9. Reactive Number Processor
        Create a reactive pipeline that:
        1. Starts with Flux.range(1, 20)
        2. Filters only even numbers
        3. Uses map() to multiply by 10
        4. Uses flatMap() to create a small delay (simulating async work)
        5. Skips first 2 items
        6. Collects final result as List using collectList()
        7. Handles any error with onErrorReturn(List.of(999))
        Homework for Project Reactor 2
        8. Uses proper lifecycle hooks to show start, each item, and completion
        Print the final list.*/
        System.out.println("=============HOMEWORK9===========");
        //Starting with numbers from 1 to 20
        Flux.range(1,20)
        //Keeping only even numbers
        .filter(number->number%2==0)
                //Multiplying each number by 10
                .map(number->number*10)
                //Simulating asynchronous work with a small delay
                .flatMap(number->Mono.delay(Duration.ofMillis(100))
                        .map(time->number))
                //Skipping the first two emitted items
                .skip(2)
                //Collecting all the remaining values into a List
                .collectList()
                //Handling any error by returning a default list
                .onErrorReturn(List.of(999))
                //Showing when the processing starts
                .doOnSubscribe(subscription -> System.out.println("Number processing started"))
               //Printing the final list when recived
                .doOnNext(result-> System.out.println("Final Result: "+result))
                //Showing when processing completes
                .doOnSuccess(result-> System.out.println("Number processing completed"))
                .block();
    }
}
