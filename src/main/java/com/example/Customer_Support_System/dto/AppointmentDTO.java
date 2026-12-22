package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AppointmentDTO {
    private Integer appointmentId;
    private Integer patientId;
    private String patientName;
    private Integer doctorId;
    private String doctorName;
    private String doctorSpecialization;
    private Integer departmentId;
    private String departmentName;
    private LocalDate appointmentDate;
    private LocalTime appointmentTime;
    private String status;  // PENDING, CONFIRMED, RESCHEDULED, CANCELLED, COMPLETED, NO_SHOW
    private String reasonForVisit;
    private String notes;
    private String cancellationReason;
    private Integer linkedTicketId;
    private String linkedTicketSubject;
    private BigDecimal doctorFee;
    private BigDecimal channelingFee;
    private BigDecimal totalPrice;
    private String paymentSlip;
    private String paymentStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
