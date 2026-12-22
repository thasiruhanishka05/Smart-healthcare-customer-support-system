package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AnalyticsSummaryDTO {
    // Ticket KPIs
    private long totalTickets;
    private long openTickets;
    private long inProgressTickets;
    private long resolvedTickets;
    private long closedTickets;
    private Double avgResolutionHours;

    // Appointment KPIs
    private long totalAppointments;
    private long pendingAppointments;
    private long confirmedAppointments;
    private long completedAppointments;
    private long cancelledAppointments;

    // Satisfaction
    private Double avgSatisfactionRating;
    private long totalFeedbacks;

    // Ticket chart data (last 7 days or filtered range)
    private List<String> ticketsByDayLabels;
    private List<Long> ticketsByDayData;

    // By category
    private List<String> categoryLabels;
    private List<Long> categoryData;

    // By department
    private List<String> departmentLabels;
    private List<Long> departmentData;
    private List<Long> departmentResolvedData;

    // By status distribution
    private Map<String, Long> statusDistribution;

    // Staff performance
    private List<StaffPerformanceDTO> staffPerformance;

    // Department performance
    private List<DepartmentPerformanceDTO> departmentPerformance;
}
