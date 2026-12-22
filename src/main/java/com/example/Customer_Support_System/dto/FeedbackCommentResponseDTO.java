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
public class FeedbackCommentResponseDTO {
    private Long id;
    private Long feedbackId;
    private Integer authorId;
    private String authorName;
    private String authorRole;
    private String comment;
    private LocalDateTime createdAt;
}
