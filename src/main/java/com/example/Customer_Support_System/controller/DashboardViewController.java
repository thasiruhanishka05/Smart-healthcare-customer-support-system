package com.example.Customer_Support_System.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardViewController {

    @GetMapping("/dashboard/analytics")
    public String showDashboard() {
        return "analytics/dashboard";
    }
}
