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
public class TicketDTO {

    private Integer ticketId;
    private String reqRefNo;
    private String subject;
    private String description;

    // Flattened, display-friendly fields instead of nested objects
    private Integer patientId;
    private String patientName;

    private String categoryName;
    private String priorityLevel;
    private String statusName;

    private String departmentName;      // nullable
    private Integer assignedStaffId;    // nullable
    private String assignedStaffName;   // nullable

    private Boolean isDeleted;

    private java.util.List<TicketUpdateDTO> updates;
    private java.util.List<TicketAttachmentDTO> attachments;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime closedAt;
    private String resolution;
}