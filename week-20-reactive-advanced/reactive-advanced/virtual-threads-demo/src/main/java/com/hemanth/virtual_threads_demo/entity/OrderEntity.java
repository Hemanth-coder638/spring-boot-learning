package com.hemanth.virtual_threads_demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name="user_orders")
@Getter
@Setter
public class OrderEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String productName;

    @Column(nullable = false)
    private Double amount;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch=FetchType.LAZY)
    @JoinColumn(name="user_id",nullable = false)
    private UserEntity user;
    public OrderEntity(){
    }
    public OrderEntity(String productName,Double amount,LocalDateTime createdAt,UserEntity user){
        this.productName=productName;
        this.amount=amount;
        this.createdAt=createdAt;
        this.user=user;
    }

}
