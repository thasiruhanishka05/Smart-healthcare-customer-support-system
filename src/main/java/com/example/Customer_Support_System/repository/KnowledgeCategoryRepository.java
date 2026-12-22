package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.KnowledgeCategory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface KnowledgeCategoryRepository extends JpaRepository<KnowledgeCategory, Integer> {

    List<KnowledgeCategory> findAllByOrderBySortOrderAscNameAsc();

    Optional<KnowledgeCategory> findByNameIgnoreCase(String name);
}
