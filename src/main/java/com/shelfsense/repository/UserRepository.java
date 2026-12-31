package com.shelfsense.repository;

import com.shelfsense.entity.User;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from User x where x.id = :id")
    Optional<User> lockById(Long id);

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);
}
