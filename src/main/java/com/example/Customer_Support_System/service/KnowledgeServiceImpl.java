package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.KnowledgeArticleDTO;
import com.example.Customer_Support_System.dto.KnowledgeCategoryDTO;
import com.example.Customer_Support_System.dto.KnowledgeDocumentDTO;
import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class KnowledgeServiceImpl implements KnowledgeService {

    private final KnowledgeArticleRepository articleRepository;
    private final KnowledgeCategoryRepository categoryRepository;
    private final KnowledgeDocumentRepository documentRepository;
    private final UserRepository userRepository;

    public KnowledgeServiceImpl(KnowledgeArticleRepository articleRepository,
                                KnowledgeCategoryRepository categoryRepository,
                                KnowledgeDocumentRepository documentRepository,
                                UserRepository userRepository) {
        this.articleRepository = articleRepository;
        this.categoryRepository = categoryRepository;
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
    }

    @Override
    public List<KnowledgeCategoryDTO> getAllCategories() {
        return categoryRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(this::mapToCategoryDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public KnowledgeCategoryDTO createCategory(KnowledgeCategoryDTO dto, Integer currentUserId) {
        verifyStaffRole(currentUserId);
        KnowledgeCategory category = new KnowledgeCategory();
        category.setName(dto.getName());
        category.setDescription(dto.getDescription());
        category.setIconName(dto.getIconName());
        category.setSortOrder(dto.getSortOrder() != null ? dto.getSortOrder() : 0);
        
        return mapToCategoryDTO(categoryRepository.save(category));
    }

    @Override
    public List<KnowledgeArticleDTO> getAllArticles() {
        return articleRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::mapToArticleDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<KnowledgeArticleDTO> getPublishedArticles() {
        return articleRepository.findByStatusOrderByCreatedAtDesc(KnowledgeArticle.ArticleStatus.PUBLISHED).stream()
                .map(this::mapToArticleDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public KnowledgeArticleDTO getArticleById(Integer articleId) {
        KnowledgeArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found"));
        
        // Increment view count
        article.setViewCount(article.getViewCount() + 1);
        articleRepository.save(article);
        
        return mapToArticleDTO(article);
    }

    @Override
    public List<KnowledgeArticleDTO> searchArticles(String query, Boolean publishedOnly) {
        List<KnowledgeArticle> results = Boolean.TRUE.equals(publishedOnly) 
                ? articleRepository.searchPublished(query)
                : articleRepository.searchAll(query);
                
        return results.stream().map(this::mapToArticleDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public KnowledgeArticleDTO createArticle(KnowledgeArticleDTO dto, Integer currentUserId) {
        verifyStaffRole(currentUserId);
        User author = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
                
        KnowledgeCategory category = categoryRepository.findById(dto.getCategoryId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
                
        KnowledgeArticle article = new KnowledgeArticle();
        article.setTitle(dto.getTitle());
        article.setContent(dto.getContent());
        article.setSummary(dto.getSummary());
        article.setCategory(category);
        article.setAuthor(author);
        
        KnowledgeArticle.ArticleStatus status = KnowledgeArticle.ArticleStatus.DRAFT;
        if (dto.getStatus() != null) {
            try {
                status = KnowledgeArticle.ArticleStatus.valueOf(dto.getStatus().toUpperCase());
            } catch (IllegalArgumentException ignored) {}
        }
        article.setStatus(status);
        article.setIsFaq(Boolean.TRUE.equals(dto.getIsFaq()));
        article.setTags(dto.getTags());
        
        return mapToArticleDTO(articleRepository.save(article));
    }

    @Override
    @Transactional
    public KnowledgeArticleDTO updateArticle(Integer articleId, KnowledgeArticleDTO dto, Integer currentUserId) {
        verifyStaffRole(currentUserId);
        KnowledgeArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
                
        if (dto.getTitle() != null) article.setTitle(dto.getTitle());
        if (dto.getContent() != null) article.setContent(dto.getContent());
        if (dto.getSummary() != null) article.setSummary(dto.getSummary());
        if (dto.getIsFaq() != null) article.setIsFaq(dto.getIsFaq());
        if (dto.getTags() != null) article.setTags(dto.getTags());
        
        if (dto.getCategoryId() != null) {
            KnowledgeCategory category = categoryRepository.findById(dto.getCategoryId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
            article.setCategory(category);
        }
        
        article.setUpdatedAt(LocalDateTime.now());
        return mapToArticleDTO(articleRepository.save(article));
    }

    @Override
    @Transactional
    public KnowledgeArticleDTO updateStatus(Integer articleId, String statusStr, Integer currentUserId) {
        verifyStaffRole(currentUserId);
        KnowledgeArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
                
        try {
            KnowledgeArticle.ArticleStatus status = KnowledgeArticle.ArticleStatus.valueOf(statusStr.toUpperCase());
            article.setStatus(status);
            article.setUpdatedAt(LocalDateTime.now());
            return mapToArticleDTO(articleRepository.save(article));
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status");
        }
    }

    @Override
    public List<KnowledgeDocumentDTO> getAllDocuments() {
        return documentRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(this::mapToDocumentDTO)
                .collect(Collectors.toList());
    }

    @Override
    public List<KnowledgeDocumentDTO> getDocumentsByCategory(Integer categoryId) {
        return documentRepository.findByCategoryCategoryIdAndIsActiveTrueOrderByCreatedAtDesc(categoryId).stream()
                .map(this::mapToDocumentDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public KnowledgeDocumentDTO uploadDocument(String title, String description, Integer categoryId, MultipartFile file, Integer currentUserId) {
        verifyStaffRole(currentUserId);
        User uploader = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
                
        KnowledgeCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
                
        KnowledgeDocument doc = new KnowledgeDocument();
        doc.setTitle(title);
        doc.setDescription(description);
        doc.setCategory(category);
        doc.setUploadedBy(uploader);
        
        if (file != null && !file.isEmpty()) {
            doc.setFileName(file.getOriginalFilename());
            doc.setFileType(file.getContentType());
            doc.setFileSize(file.getSize());
        } else {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is required");
        }
        
        return mapToDocumentDTO(documentRepository.save(doc));
    }

    @Override
    @Transactional
    public void deleteArticle(Integer articleId, Integer currentUserId) {
        verifyStaffRole(currentUserId);
        KnowledgeArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article not found"));
        articleRepository.delete(article);
    }

    @Override
    @Transactional
    public void deleteDocument(Integer documentId, Integer currentUserId) {
        verifyStaffRole(currentUserId);
        KnowledgeDocument document = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Document not found"));
        documentRepository.delete(document);
    }

    @Override
    @Transactional
    public void deleteCategory(Integer categoryId, Integer currentUserId) {
        verifyStaffRole(currentUserId);
        KnowledgeCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found"));
        
        List<KnowledgeArticle> articles = articleRepository.findByCategory_CategoryId(categoryId);
        for (KnowledgeArticle article : articles) {
            article.setCategory(null);
        }
        articleRepository.saveAll(articles);

        List<KnowledgeDocument> documents = documentRepository.findByCategory_CategoryId(categoryId);
        for (KnowledgeDocument document : documents) {
            document.setCategory(null);
        }
        documentRepository.saveAll(documents);

        categoryRepository.delete(category);
    }

    private void verifyStaffRole(Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        if (user.getRole() == User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only staff can modify knowledge base");
        }
    }

    private KnowledgeCategoryDTO mapToCategoryDTO(KnowledgeCategory cat) {
        KnowledgeCategoryDTO dto = new KnowledgeCategoryDTO();
        dto.setCategoryId(cat.getCategoryId());
        dto.setName(cat.getName());
        dto.setDescription(cat.getDescription());
        dto.setIconName(cat.getIconName());
        dto.setSortOrder(cat.getSortOrder());
        return dto;
    }

    private KnowledgeArticleDTO mapToArticleDTO(KnowledgeArticle art) {
        KnowledgeArticleDTO dto = new KnowledgeArticleDTO();
        dto.setArticleId(art.getArticleId());
        dto.setTitle(art.getTitle());
        dto.setContent(art.getContent());
        dto.setSummary(art.getSummary());
        
        if (art.getCategory() != null) {
            dto.setCategoryId(art.getCategory().getCategoryId());
            dto.setCategoryName(art.getCategory().getName());
        }
        
        if (art.getAuthor() != null) {
            dto.setAuthorId(art.getAuthor().getUserId());
            dto.setAuthorName(art.getAuthor().getFirstName() + " " + art.getAuthor().getLastName());
        }
        
        dto.setStatus(art.getStatus().name());
        dto.setViewCount(art.getViewCount());
        dto.setIsFaq(art.getIsFaq());
        dto.setTags(art.getTags());
        dto.setCreatedAt(art.getCreatedAt());
        dto.setUpdatedAt(art.getUpdatedAt());
        
        return dto;
    }

    private KnowledgeDocumentDTO mapToDocumentDTO(KnowledgeDocument doc) {
        KnowledgeDocumentDTO dto = new KnowledgeDocumentDTO();
        dto.setDocumentId(doc.getDocumentId());
        dto.setTitle(doc.getTitle());
        dto.setDescription(doc.getDescription());
        
        if (doc.getCategory() != null) {
            dto.setCategoryId(doc.getCategory().getCategoryId());
            dto.setCategoryName(doc.getCategory().getName());
        }
        
        dto.setFileName(doc.getFileName());
        dto.setFileType(doc.getFileType());
        dto.setFileSize(doc.getFileSize());
        
        if (doc.getUploadedBy() != null) {
            dto.setUploadedByUserId(doc.getUploadedBy().getUserId());
            dto.setUploadedByName(doc.getUploadedBy().getFirstName() + " " + doc.getUploadedBy().getLastName());
        }
        
        dto.setIsActive(doc.getIsActive());
        dto.setDownloadCount(doc.getDownloadCount());
        dto.setCreatedAt(doc.getCreatedAt());
        
        return dto;
    }
}
