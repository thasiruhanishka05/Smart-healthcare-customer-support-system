package com.example.Customer_Support_System.dto;

import java.time.LocalDate;

public record DailyRequestCountDTO(
        LocalDate date,
        long requestCount
) {
}
