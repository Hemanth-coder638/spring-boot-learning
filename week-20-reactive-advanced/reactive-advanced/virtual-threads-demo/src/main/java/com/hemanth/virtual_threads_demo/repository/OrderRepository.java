package com.hemanth.virtual_threads_demo.repository;

import com.hemanth.virtual_threads_demo.entity.OrderEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<OrderEntity,Long> {
    //Find the latest order for a particular user
    Optional<OrderEntity> findFirstByUser_IdOrderByCreatedAtDesc(Long userId);
}
