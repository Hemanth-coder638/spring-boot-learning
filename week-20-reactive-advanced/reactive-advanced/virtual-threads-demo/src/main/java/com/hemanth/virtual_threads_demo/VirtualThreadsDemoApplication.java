package com.hemanth.virtual_threads_demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/*Problem 1 - Virtual Threads
You have a standard Spring MVC application with the following blocking controller:
@GetMapping("/users/{id}")
public UserResponse getUser(@PathVariable Long id) {
    UserResponse user = userService.findById(id);
    OrderResponse order = orderService.findLatestOrder(id);
    return user.withLatestOrder(order);
}
Tasks:
Enable virtual threads with a single config change*/

@SpringBootApplication
public class VirtualThreadsDemoApplication {

	public static void main(String[] args) {
		SpringApplication.run(VirtualThreadsDemoApplication.class, args);
	}

}
