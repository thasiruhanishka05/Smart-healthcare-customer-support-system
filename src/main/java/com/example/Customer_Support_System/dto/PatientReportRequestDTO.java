package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PatientReportRequestDTO {
    private Integer patientId;
    private Long serviceRequestId;
    private String title;
    private String description;
    private MultipartFile file;
}
