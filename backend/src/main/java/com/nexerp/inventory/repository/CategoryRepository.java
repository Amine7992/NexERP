package com.nexerp.inventory.repository;

import com.nexerp.inventory.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {
    List<Category> findByDeletedAtIsNull();

    boolean existsByNameAndDeletedAtIsNull(String name);
}
