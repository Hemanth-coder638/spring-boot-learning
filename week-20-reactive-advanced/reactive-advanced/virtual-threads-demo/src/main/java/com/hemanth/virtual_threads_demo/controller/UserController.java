package com.hemanth.virtual_threads_demo.controller;

import com.hemanth.virtual_threads_demo.dto.UserResponse;
import com.hemanth.virtual_threads_demo.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;
    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable Long id){
        //Fetching user details and the latest order
        return userService.findUserWithLatestOrder(id);
    }
    @GetMapping("/{id}/benchmark")
    public UserResponse benchmarkUser(@PathVariable Long id){
        //Fetching database records and simulate blocking I/O
        Thread currentThread = Thread.currentThread();

        System.out.println("================================");
        System.out.println("Thread Name: " + currentThread);
        System.out.println("Is Virtual Thread: "
                + currentThread.isVirtual());
        System.out.println("================================");

        return userService.findUserForBenchmark(id);
    }
}
