package com.hemanth.virtual_threads_demo.dto;

public record UserResponse(Long id,String name,String email,OrderResponse latestOrder) {

}
