package com.fintrack.category;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByTypeOrderByIdAsc(TransactionType type);

    List<Category> findAllByOrderByIdAsc();
}
