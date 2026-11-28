package com.hemanth.virtual_threads_demo.entity;

import jakarta.persistence.*;
import lombok.Getter;

@Entity
@Table(name= "app_users")
@Getter
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable=false,unique=true)
    private String email;
    public UserEntity(){}
    public UserEntity(String name,String email){
        this.name=name;
        this.email=email;
    }
}
