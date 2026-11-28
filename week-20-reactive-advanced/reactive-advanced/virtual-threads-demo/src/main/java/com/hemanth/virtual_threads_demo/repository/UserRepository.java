package com.hemanth.virtual_threads_demo.repository;

import com.hemanth.virtual_threads_demo.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity,Long> {

}
