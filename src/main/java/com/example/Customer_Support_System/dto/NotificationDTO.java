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
public class NotificationDTO {
    private Integer notificationId;
    private Integer recipientId;
    private String type;
    private String title;
    private String message;
    private Boolean isRead;
    private String relatedEntityType;
    private Integer relatedEntityId;
    private LocalDateTime createdAt;
}
