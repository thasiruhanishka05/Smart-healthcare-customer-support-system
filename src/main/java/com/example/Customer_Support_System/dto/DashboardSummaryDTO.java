package com.example.Customer_Support_System.dto;

public record DashboardSummaryDTO(
        long totalRequests,
        long pendingCases,
        long casesClosed,
        double averageResponseTimeMinutes,
        double averageResolutionTimeHours,
        double patientSatisfactionOutOf5,
        double departmentEfficiencyPercent
) {
}
