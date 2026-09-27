package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AddressRepository extends JpaRepository<Address, Long> {
    List<Address> findByUserId(Long userId); // list all addresses for a user
}