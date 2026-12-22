package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.KnowledgeArticle;
import com.example.Customer_Support_System.entity.KnowledgeArticle.ArticleStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface KnowledgeArticleRepository extends JpaRepository<KnowledgeArticle, Integer> {

    List<KnowledgeArticle> findByStatusOrderByCreatedAtDesc(ArticleStatus status);

    List<KnowledgeArticle> findByCategoryCategoryIdAndStatusOrderByCreatedAtDesc(Integer categoryId, ArticleStatus status);

    List<KnowledgeArticle> findByIsFaqTrueAndStatusOrderByViewCountDesc(ArticleStatus status);

    @Query("SELECT a FROM KnowledgeArticle a WHERE a.status = 'PUBLISHED' AND (" +
            "LOWER(a.title) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.summary) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.tags) LIKE LOWER(CONCAT('%', :query, '%')))")
    List<KnowledgeArticle> searchPublished(@Param("query") String query);

    @Query("SELECT a FROM KnowledgeArticle a WHERE " +
            "LOWER(a.title) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.summary) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(a.tags) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<KnowledgeArticle> searchAll(@Param("query") String query);

    List<KnowledgeArticle> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COUNT(a) FROM KnowledgeArticle a WHERE a.status = :status")
    long countByStatus(@Param("status") ArticleStatus status);

    List<KnowledgeArticle> findByCategory_CategoryId(Integer categoryId);
}
