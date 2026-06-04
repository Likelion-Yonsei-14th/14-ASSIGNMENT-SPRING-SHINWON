package com.example.shopapp.repository;

import com.example.shopapp.domain.Product;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByOrderByCreatedAtDesc();

    List<Product> findByNameContainingOrderByCreatedAtDesc(String keyword);
}
