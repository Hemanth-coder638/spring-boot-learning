package com.hemanth.virtual_threads_demo.config;

import com.hemanth.virtual_threads_demo.entity.OrderEntity;
import com.hemanth.virtual_threads_demo.entity.UserEntity;
import com.hemanth.virtual_threads_demo.repository.OrderRepository;
import com.hemanth.virtual_threads_demo.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.LocalDateTime;
import java.util.List;

@Configuration
public class DataLoader {
    @Bean
    CommandLineRunner loadData(UserRepository userRepository, OrderRepository orderRepository){
        return args -> {
            //Inserting sample data only when the database is empty
            if(userRepository.count()>0){
                return;
            }
            UserEntity user1=new UserEntity("Hemanth","hemanth@gmail.com");
            UserEntity user2=new UserEntity("rahul","rahul@gmail.com");
            UserEntity user3=new UserEntity("Arun","arun@gmail.com");
            UserEntity user4=new UserEntity("Kiran","kiran@gmail.com");
            UserEntity user5=new UserEntity("Suresh","suresh@gmail.com");
            userRepository.saveAll(List.of(user1,user2,user3,user4,user5));
            //Inserting sample orders for the users
            orderRepository.saveAll(List.of(
                     new OrderEntity("Laptop",55000.0,LocalDateTime.now().minusDays(1),user1)
                    ,new OrderEntity("Keyboard",1500.0,LocalDateTime.now(),user1)
                    ,new OrderEntity("Mouse",800.0,LocalDateTime.now(),user2)
                    ,new OrderEntity("Monitor",12000.0,LocalDateTime.now(),user3)
                    ,new OrderEntity("Headphones",2500.0,LocalDateTime.now(),user4)
                    ));
            System.out.println("Sample database records inserted!");
        };
    }
}
