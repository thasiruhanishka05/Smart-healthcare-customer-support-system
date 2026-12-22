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
public class KnowledgeDocumentDTO {
    private Integer documentId;
    private String title;
    private String description;
    private Integer categoryId;
    private String categoryName;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private Integer uploadedByUserId;
    private String uploadedByName;
    private Boolean isActive;
    private Integer downloadCount;
    private LocalDateTime createdAt;
}
