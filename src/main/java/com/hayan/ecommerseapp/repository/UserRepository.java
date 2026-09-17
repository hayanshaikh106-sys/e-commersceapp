//Basically my Java code is talking to a database.
package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    // Email se user dhoondhne ke liye — login ke time kaam aayega
    Optional<User> findByEmail(String email);

    // Check karega ki email pehle se registered hai ya nahi — register ke time kaam aayega
    boolean existsByEmail(String email);




}
