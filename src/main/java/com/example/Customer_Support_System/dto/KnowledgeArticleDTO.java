package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeArticleDTO {
    private Integer articleId;
    private String title;
    private String content;
    private String summary;
    private Integer categoryId;
    private String categoryName;
    private Integer authorId;
    private String authorName;
    private String status;  // DRAFT, PUBLISHED, ARCHIVED
    private Integer viewCount;
    private Boolean isFaq;
    private String tags;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
