package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.KnowledgeDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocument, Integer> {

    List<KnowledgeDocument> findByIsActiveTrueOrderByCreatedAtDesc();

    List<KnowledgeDocument> findByCategoryCategoryIdAndIsActiveTrueOrderByCreatedAtDesc(Integer categoryId);

    List<KnowledgeDocument> findAllByOrderByCreatedAtDesc();

    List<KnowledgeDocument> findByCategory_CategoryId(Integer categoryId);
}
