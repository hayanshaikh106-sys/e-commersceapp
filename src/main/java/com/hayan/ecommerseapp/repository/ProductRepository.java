package com.hayan.ecommerseapp.repository;

import com.hayan.ecommerseapp.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {
    long countByCategoryId(Long categoryId);
    // Spring Data JPA auto-generates: SELECT COUNT(*) FROM products WHERE category_id = ?
}