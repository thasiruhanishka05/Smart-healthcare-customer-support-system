package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConversationDTO {
    private Integer conversationId;
    private Integer patientId;
    private String patientName;
    private String subject;
    private String status;   // OPEN, CLOSED
    private Integer assignedStaffId;
    private String assignedStaffName;
    private Integer linkedTicketId;
    private String linkedTicketSubject;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<MessageDTO> messages;
    private String lastMessagePreview;
    private Integer unreadCount;
}
