package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentPerformanceDTO {
    private Integer departmentId;
    private String departmentName;
    private long totalRequests;
    private long resolvedRequests;
    private long pendingTickets;
    private Double avgResolutionHours;
    private Double efficiencyPercent;

    public DepartmentPerformanceDTO(String departmentName, long totalRequests, long resolvedRequests, Double avgResolutionHours, Double efficiencyPercent) {
        this.departmentName = departmentName;
        this.totalRequests = totalRequests;
        this.resolvedRequests = resolvedRequests;
        this.avgResolutionHours = avgResolutionHours;
        this.efficiencyPercent = efficiencyPercent;
    }

    public String departmentName() { return departmentName; }
    public long totalRequests() { return totalRequests; }
    public long resolvedRequests() { return resolvedRequests; }
    public Double avgResolutionHours() { return avgResolutionHours; }
    public Double efficiencyPercent() { return efficiencyPercent; }
}
