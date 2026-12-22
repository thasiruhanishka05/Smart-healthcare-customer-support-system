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
public class TicketUpdateDTO {

    private Integer updateId;
    private Integer ticketId;
    private String authorName;
    private String authorRole;
    private String updateType;
    private String message;
    private LocalDateTime createdAt;
}
