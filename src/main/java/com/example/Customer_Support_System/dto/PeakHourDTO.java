package com.example.Customer_Support_System.dto;

public record PeakHourDTO(
        int hourOfDay,
        long requestCount
) {
}
