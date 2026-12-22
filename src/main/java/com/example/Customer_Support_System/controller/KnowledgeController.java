package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.KnowledgeArticleDTO;
import com.example.Customer_Support_System.dto.KnowledgeCategoryDTO;
import com.example.Customer_Support_System.dto.KnowledgeDocumentDTO;
import com.example.Customer_Support_System.service.KnowledgeService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/api/knowledge", "/api/knowledge-base"})
@CrossOrigin(origins = "*")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    @GetMapping("/categories")
    public ResponseEntity<List<KnowledgeCategoryDTO>> getAllCategories() {
        return ResponseEntity.ok(knowledgeService.getAllCategories());
    }

    @PostMapping("/categories")
    public ResponseEntity<KnowledgeCategoryDTO> createCategory(
            @RequestBody KnowledgeCategoryDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return new ResponseEntity<>(knowledgeService.createCategory(dto, currentUserId), HttpStatus.CREATED);
    }

    @GetMapping("/articles")
    public ResponseEntity<List<KnowledgeArticleDTO>> getArticles(
            @RequestParam(required = false) String query,
            @RequestParam(required = false, defaultValue = "false") Boolean all) {
        if (query != null && !query.trim().isEmpty()) {
            return ResponseEntity.ok(knowledgeService.searchArticles(query, !all));
        }
        return ResponseEntity.ok(all ? knowledgeService.getAllArticles() : knowledgeService.getPublishedArticles());
    }

    @GetMapping("/articles/{id}")
    public ResponseEntity<KnowledgeArticleDTO> getArticleById(@PathVariable Integer id) {
        return ResponseEntity.ok(knowledgeService.getArticleById(id));
    }

    @PostMapping("/articles")
    public ResponseEntity<KnowledgeArticleDTO> createArticle(
            @RequestBody KnowledgeArticleDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return new ResponseEntity<>(knowledgeService.createArticle(dto, currentUserId), HttpStatus.CREATED);
    }

    @PutMapping("/articles/{id}")
    public ResponseEntity<KnowledgeArticleDTO> updateArticle(
            @PathVariable Integer id,
            @RequestBody KnowledgeArticleDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(knowledgeService.updateArticle(id, dto, currentUserId));
    }

    @PatchMapping("/articles/{id}/status")
    public ResponseEntity<KnowledgeArticleDTO> updateStatus(
            @PathVariable Integer id,
            @RequestParam String status,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(knowledgeService.updateStatus(id, status, currentUserId));
    }

    @GetMapping("/documents")
    public ResponseEntity<List<KnowledgeDocumentDTO>> getDocuments(
            @RequestParam(required = false) Integer categoryId) {
        if (categoryId != null) {
            return ResponseEntity.ok(knowledgeService.getDocumentsByCategory(categoryId));
        }
        return ResponseEntity.ok(knowledgeService.getAllDocuments());
    }

    @PostMapping("/documents")
    public ResponseEntity<KnowledgeDocumentDTO> uploadDocument(
            @RequestParam String title,
            @RequestParam(required = false) String description,
            @RequestParam Integer categoryId,
            @RequestParam MultipartFile file,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return new ResponseEntity<>(
                knowledgeService.uploadDocument(title, description, categoryId, file, currentUserId),
                HttpStatus.CREATED
        );
    }

    @DeleteMapping("/articles/{id}")
    public ResponseEntity<Map<String, String>> deleteArticle(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        knowledgeService.deleteArticle(id, currentUserId);
        Map<String, String> body = new HashMap<>();
        body.put("message", "Article " + id + " deleted successfully.");
        return ResponseEntity.ok(body);
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<Map<String, String>> deleteDocument(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        knowledgeService.deleteDocument(id, currentUserId);
        Map<String, String> body = new HashMap<>();
        body.put("message", "Document " + id + " deleted successfully.");
        return ResponseEntity.ok(body);
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<Map<String, String>> deleteCategory(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        knowledgeService.deleteCategory(id, currentUserId);
        Map<String, String> body = new HashMap<>();
        body.put("message", "Category " + id + " deleted successfully.");
        return ResponseEntity.ok(body);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", ex.getStatusCode().value());
        body.put("message", ex.getReason());
        return new ResponseEntity<>(body, ex.getStatusCode());
    }
}
