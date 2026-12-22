package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.KnowledgeArticleDTO;
import com.example.Customer_Support_System.dto.KnowledgeCategoryDTO;
import com.example.Customer_Support_System.dto.KnowledgeDocumentDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface KnowledgeService {
    List<KnowledgeCategoryDTO> getAllCategories();
    KnowledgeCategoryDTO createCategory(KnowledgeCategoryDTO dto, Integer currentUserId);
    
    List<KnowledgeArticleDTO> getAllArticles();
    List<KnowledgeArticleDTO> getPublishedArticles();
    KnowledgeArticleDTO getArticleById(Integer articleId);
    List<KnowledgeArticleDTO> searchArticles(String query, Boolean publishedOnly);
    KnowledgeArticleDTO createArticle(KnowledgeArticleDTO dto, Integer currentUserId);
    KnowledgeArticleDTO updateArticle(Integer articleId, KnowledgeArticleDTO dto, Integer currentUserId);
    KnowledgeArticleDTO updateStatus(Integer articleId, String status, Integer currentUserId);
    
    List<KnowledgeDocumentDTO> getAllDocuments();
    List<KnowledgeDocumentDTO> getDocumentsByCategory(Integer categoryId);
    KnowledgeDocumentDTO uploadDocument(String title, String description, Integer categoryId, MultipartFile file, Integer currentUserId);
    void deleteArticle(Integer articleId, Integer currentUserId);
    void deleteDocument(Integer documentId, Integer currentUserId);
    void deleteCategory(Integer categoryId, Integer currentUserId);
}
