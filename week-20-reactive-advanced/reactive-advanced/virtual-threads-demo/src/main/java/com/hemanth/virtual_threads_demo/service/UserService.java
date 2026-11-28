package com.hemanth.virtual_threads_demo.service;

import com.hemanth.virtual_threads_demo.dto.OrderResponse;
import com.hemanth.virtual_threads_demo.dto.UserResponse;
import com.hemanth.virtual_threads_demo.entity.OrderEntity;
import com.hemanth.virtual_threads_demo.entity.UserEntity;
import com.hemanth.virtual_threads_demo.repository.OrderRepository;
import com.hemanth.virtual_threads_demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.slf4j.LoggerFactory;
import org.slf4j.Logger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;


@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    @Value("${benchmark.delay-ms:500}")
    private long benchmarkDelay;
    private static final Logger log= LoggerFactory.getLogger(UserService.class);

    public UserResponse findUserWithLatestOrder(Long id){
        log.info("Fetching user from database: {}",id);
        //Displaying the thread handling this request
        logThreadDetails();
        //Fetching user details from Postgresql
        UserEntity user=userRepository.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));
        //Fetching the latest order for the given user
        OrderEntity order=orderRepository.findFirstByUser_IdOrderByCreatedAtDesc(id).orElse(null);
        OrderResponse orderResponse=null;
        if(order!=null){
            orderResponse=new OrderResponse(order.getId(), order.getProductName(), order.getAmount());
        }
        //Combining user and order information
        return new UserResponse(user.getId(),user.getName(),user.getEmail(),orderResponse);
    }

    public UserResponse findUserForBenchmark(Long id){
        //Performing actual database operations first
        UserResponse response= findUserWithLatestOrder(id);
        try{
            //Simulating a blocking  I/O wait after database access.
            //This lets us compare how both thread models handle waiting
            Thread.sleep(benchmarkDelay);
        } catch (InterruptedException e) {
            throw new IllegalStateException("Benchmark operation was interrupted ",e);
        }
        return response;
    }

    private void logThreadDetails(){
        Thread currentThread=Thread.currentThread();
        log.info("Current thread: {}",currentThread);
        log.info("Is virtual thread: {}",currentThread.isVirtual());
    }
}
