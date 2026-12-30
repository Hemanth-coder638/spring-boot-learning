# Homework 1 – Spring MVC with Virtual Threads
### Screen Recording of Coding Part

https://github.com/user-attachments/assets/3848d815-daec-48a1-adfd-434cfcb8ffbf

### Screen Recording of Output Part

https://github.com/user-attachments/assets/5097bbd8-4d4e-4f49-84d8-85eccd9ac987

## 1. Introduction

In this homework, I explored how virtual threads work in Spring Boot applications and compared their behaviour with traditional platform threads.

The main objective of this homework was to understand how Spring MVC handles concurrent HTTP requests using platform threads and how we can enable virtual threads to handle blocking operations more efficiently.

I implemented a Spring Boot application using Spring MVC, Spring Data JPA, and PostgreSQL. I also performed load testing using Apache Benchmark to compare both threading approaches under different concurrency levels.

## 2. Technologies Used

- Java 24
- Spring Boot 4.2.0
- Spring MVC
- Spring Data JPA
- PostgreSQL
- Hibernate
- Apache Tomcat
- Apache Benchmark (ApacheBench)
- Ubuntu on WSL2
- IntelliJ IDEA
- Postman

## 3. Project Implementation

First, I created a Spring Boot project with the required dependencies.

I used Spring Web for building REST APIs, Spring Data JPA for database operations, and PostgreSQL as the database.

I configured the application to run on port `8043`.

I also created the required database and connected my Spring Boot application to PostgreSQL.

### Database Integration

I created User and Order entities along with their respective JPA repositories.

The application retrieves user information and the latest order from PostgreSQL whenever the benchmark API is called.

This ensures that the application performs actual database operations before executing the simulated blocking operation.

## 4. Benchmark API Implementation

I created a REST endpoint:

`GET /api/v1/users/{id}/benchmark`

For example:

`http://localhost:8043/api/v1/users/1/benchmark`

Whenever I send a request to this endpoint, the application performs the following operations:

1. Receives the HTTP request through the Spring MVC controller.
2. Retrieves the user information from PostgreSQL using Spring Data JPA.
3. Retrieves the latest order associated with that user.
4. Performs a simulated blocking operation using `Thread.sleep()`.
5. Returns the response to the client.

I configured the simulated delay to 2000 milliseconds.

```properties
benchmark.delay-ms=2000
```

I added this delay to simulate a blocking operation so that I could observe how platform threads and virtual threads behave when multiple requests are waiting.

## 5. Understanding Virtual Threads in Spring Boot

Before performing the benchmark, I wanted to understand how Spring Boot handles requests using different thread models.

By default, Spring MVC applications handle requests using platform threads managed by the servlet container.

Java also provides virtual threads, which are lightweight threads designed to make applications handle large numbers of concurrent blocking tasks more efficiently.

Spring Boot provides a configuration property to enable virtual threads:

```properties
spring.threads.virtual.enabled=true
```

When I set this property to `false`, the application uses the traditional platform-thread request handling.

When I set it to `true`, Spring Boot configures supported request handling to use virtual threads.

I also kept the Tomcat and database connection pool configurations unchanged during the benchmark experiments.

## 6. Verifying Virtual Threads

Before starting the load test, I verified whether the application was actually using virtual threads.

For this purpose, I temporarily added the following code inside my benchmark controller:

```java
Thread currentThread = Thread.currentThread();

System.out.println("================================");
System.out.println("Thread Name: " + currentThread);
System.out.println("Is Virtual Thread: "
        + currentThread.isVirtual());
System.out.println("================================");
```

I tested the API using Postman with both configurations.

### Platform Threads

When virtual threads were disabled, the console showed a Tomcat request-handling thread similar to:

```text
Thread Name: Thread[#45,http-nio-8043-exec-1,5,main]
Is Virtual Thread: false
```

### Virtual Threads

When virtual threads were enabled, the console showed:

```text
Thread Name: VirtualThread[#52,tomcat-handler-1]/runnable@ForkJoinPool-1-worker-2
Is Virtual Thread: true
```

From these results, I confirmed that the application was using platform threads when virtual threads were disabled and virtual threads when enabled.

## 7. Installing Apache Benchmark

For load testing, I used Apache Benchmark (ApacheBench), a command-line tool that sends multiple HTTP requests to a server and measures its performance.

I installed Ubuntu on Windows using WSL2.

Then I installed Apache Benchmark using the following commands:

```bash
sudo apt update
sudo apt install apache2-utils -y
```

To verify the installation:

```bash
ab -V
```

Since my Spring Boot application was running on Windows and Apache Benchmark was running inside Ubuntu WSL2, I used the Windows host IP address to access the application.

My benchmark API URL was:

```text
http://10.44.9.186:8043/api/v1/users/1/benchmark
```

## 8. Apache Benchmark Command

I used the following command to perform load testing:

```bash
ab -n 1000 -c 50 -s 300 http://10.44.9.186:8043/api/v1/users/1/benchmark
```

Explanation:

- `ab` – Executes Apache Benchmark.
- `-n 1000` – Sends a total of 1000 HTTP requests.
- `-c 50` – Sends up to 50 concurrent requests.
- `-s 300` – Sets the socket timeout to 300 seconds.
- URL – Specifies the benchmark API endpoint.

I performed the tests with concurrency levels of 50 and 100.

For each concurrency level, I tested both platform threads and virtual threads.

I restarted the application after changing the virtual-thread configuration and kept the other settings unchanged.

## 9. Benchmark Results

I configured the benchmark delay to 2000 milliseconds and performed the following experiments.

### Experiment 1: Concurrency Level 50

I first disabled virtual threads:

```properties
spring.threads.virtual.enabled=false
```

Then I enabled virtual threads:

```properties
spring.threads.virtual.enabled=true
```

I executed the same Apache Benchmark command twice, once for each configuration.

| Metric | Platform Threads | Virtual Threads |
|---|---:|---:|
| Total Requests | 1000 | 1000 |
| Concurrency | 50 | 50 |
| Total Time | 45.487 sec | 45.099 sec |
| Requests Per Second | 21.98 | 22.17 |
| Average Response Time | 2274.35 ms | 2254.97 ms |
| Median Response Time | 2025 ms | 2024 ms |
| Failed Requests | 0 | 0 |

### Experiment 2: Concurrency Level 100

Next, I increased the concurrency level to 100 while keeping the remaining configurations unchanged.

I first tested with platform threads and then repeated the test with virtual threads.

| Metric | Platform Threads | Virtual Threads |
|---|---:|---:|
| Total Requests | 1000 | 1000 |
| Concurrency | 100 | 100 |
| Total Time | 43.225 sec | 45.019 sec |
| Requests Per Second | 23.13 | 22.21 |
| Average Response Time | 4322.49 ms | 4501.93 ms |
| Median Response Time | 4032 ms | 4031 ms |
| Failed Requests | 0 | 0 |

## 10. Understanding the Benchmark Results

After completing both experiments, I observed that virtual threads did not produce a significant performance improvement in my current setup.

At concurrency 50, virtual threads showed slightly higher throughput than platform threads.

At concurrency 100, platform threads showed slightly higher throughput than virtual threads.

However, the differences were small, and the median response times were almost identical.

All benchmark requests completed successfully without any failed requests.

One important observation is that increasing concurrency from 50 to 100 increased the average response time significantly.

This happened partly because I configured:

```properties
server.tomcat.threads.max=50
```

With platform threads, the servlet container has a maximum of 50 request-handling threads. When more requests arrive concurrently, additional requests must wait for available threads.

Virtual threads reduce the cost of managing many waiting threads, but they do not automatically make database queries faster or remove other application bottlenecks.

Also, my simulated `Thread.sleep()` happens after the database operations. Therefore, it demonstrates blocking request handling rather than a slow database query holding a connection.

## 11. What I Learned

Through this homework, I learned:

1. How Spring MVC handles HTTP requests using platform threads.
2. What virtual threads are and why Java introduced them.
3. How to enable virtual threads in Spring Boot.
4. How to verify whether the current request is running on a virtual thread.
5. How to integrate Spring Data JPA with PostgreSQL.
6. How blocking operations affect concurrent request handling.
7. How to install and use Apache Benchmark on Ubuntu WSL2.
8. How to measure throughput, response time, and failed requests.
9. How concurrency levels affect application performance.
10. Why virtual threads do not guarantee higher throughput in every application.

## 12. Conclusion

In this homework, I successfully implemented a Spring MVC application integrated with PostgreSQL and tested it using both platform threads and virtual threads.

I verified that Spring Boot was correctly switching between the two threading models.

I also performed load testing using Apache Benchmark with 1000 requests at concurrency levels of 50 and 100.

From my experiments, I understood that virtual threads are useful for applications that handle a large number of concurrent blocking operations because they are lightweight compared with traditional platform threads.

However, they do not automatically improve every application's performance. Actual results depend on factors such as CPU resources, database connection pools, application architecture, and workload characteristics.

Overall, this homework helped me understand the practical differences between platform threads and virtual threads and how to evaluate application performance through load testing.
