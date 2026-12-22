package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FeedbackResponseDTO {
    private Long id;
    private Long serviceRequestId;
    private String requestNumber;
    private String requestTitle;
    private String departmentName;
    private String patientName;
    private Integer rating;
    private String comment;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean edited;
    private List<FeedbackCommentResponseDTO> comments = new ArrayList<>();

    public Boolean isEdited() {
        return edited;
    }
}
