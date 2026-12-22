package com.example.Customer_Support_System.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Serves the "Generated Reports" page itself (the HTML, not the data).
 * The page then calls ReportsApiController's endpoints via JavaScript
 * to actually load, download, and delete reports.
 */
@Controller
public class ReportsViewController {

    @GetMapping("/reports")
    public String showReports() {
        return "analytics/reports";
    }
}
