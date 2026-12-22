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
public class PatientReportResponseDTO {
    private Long id;
    private Integer patientId;
    private String patientName;
    private Integer createdById;
    private String createdByName;
    private String departmentName;
    private Long serviceRequestId;
    private String title;
    private String description;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean edited;
}
