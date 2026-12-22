package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StaffPerformanceDTO {
    private Integer staffId;
    private String staffName;
    private String role;
    private long assignedTickets;
    private long resolvedRequests;
    private Double avgResolutionHours;

    public StaffPerformanceDTO(String staffName, long resolvedRequests, Double avgResolutionHours) {
        this.staffName = staffName;
        this.resolvedRequests = resolvedRequests;
        this.avgResolutionHours = avgResolutionHours;
    }

    public String staffName() { return staffName; }
    public long resolvedRequests() { return resolvedRequests; }
    public Double avgResolutionHours() { return avgResolutionHours; }
}
