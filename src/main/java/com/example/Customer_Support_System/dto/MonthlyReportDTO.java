package com.example.Customer_Support_System.dto;

public record MonthlyReportDTO(
        String month,
        long totalRequests,
        long resolvedRequests,
        double averageResolutionTimeHours
) {
}
