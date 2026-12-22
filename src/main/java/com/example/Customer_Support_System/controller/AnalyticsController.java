package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.CategoryCountDTO;
import com.example.Customer_Support_System.dto.DailyRequestCountDTO;
import com.example.Customer_Support_System.dto.DashboardSummaryDTO;
import com.example.Customer_Support_System.dto.DepartmentPerformanceDTO;
import com.example.Customer_Support_System.dto.MonthlyReportDTO;
import com.example.Customer_Support_System.dto.PeakHourDTO;
import com.example.Customer_Support_System.dto.StaffPerformanceDTO;
import com.example.Customer_Support_System.service.AnalyticsService;
import com.example.Customer_Support_System.service.PdfExportService;
import com.example.Customer_Support_System.service.ReportStorageService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API for the Service Analytics & Healthcare Performance Dashboard.
 *
 * Module owner: IT25102286 (Piyasingha U.D.S.S.)
 *
 * All endpoints except exportPdf() are @GetMapping reads, since this
 * is primarily a reporting module. exportPdf() is the one exception -
 * see the note on that method below.
 */
@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final PdfExportService pdfExportService;
    private final ReportStorageService reportStorageService;

    public AnalyticsController(AnalyticsService analyticsService,
                                PdfExportService pdfExportService,
                                ReportStorageService reportStorageService) {
        this.analyticsService = analyticsService;
        this.pdfExportService = pdfExportService;
        this.reportStorageService = reportStorageService;
    }

    /**
     * GET /api/analytics/summary
     * Returns the seven KPI values shown in the cards at the top of the dashboard.
     */
    @GetMapping("/summary")
    public DashboardSummaryDTO getSummary() {
        return analyticsService.getSummary();
    }

    /**
     * GET /api/analytics/daily-requests?days=7
     * Feeds the "Daily Requests" line chart.
     */
    @GetMapping("/daily-requests")
    public List<DailyRequestCountDTO> getDailyRequests(@RequestParam(defaultValue = "7") int days) {
        return analyticsService.getDailyRequestCounts(days);
    }

    /**
     * GET /api/analytics/department-performance
     * Feeds the "Department Performance" bar chart.
     */
    @GetMapping("/department-performance")
    public List<DepartmentPerformanceDTO> getDepartmentPerformance() {
        return analyticsService.getDepartmentPerformance();
    }

    /**
     * GET /api/analytics/staff-performance
     * Feeds the "Staff Performance" chart.
     */
    @GetMapping("/staff-performance")
    public List<StaffPerformanceDTO> getStaffPerformance() {
        return analyticsService.getStaffPerformance();
    }

    /**
     * GET /api/analytics/common-complaints?limit=5
     * Feeds the "Most Common Complaints" pie chart.
     */
    @GetMapping("/common-complaints")
    public List<CategoryCountDTO> getCommonComplaints(@RequestParam(defaultValue = "5") int limit) {
        return analyticsService.getMostCommonComplaints(limit);
    }

    /**
     * GET /api/analytics/peak-hours
     * Feeds the "Peak Support Hours" bar chart.
     */
    @GetMapping("/peak-hours")
    public List<PeakHourDTO> getPeakHours() {
        return analyticsService.getPeakSupportHours();
    }

    /**
     * GET /api/analytics/monthly-report?months=6
     * Feeds the "Monthly Report" line chart.
     */
    @GetMapping("/monthly-report")
    public List<MonthlyReportDTO> getMonthlyReport(@RequestParam(defaultValue = "6") int months) {
        return analyticsService.getMonthlyReport(months);
    }

    /**
     * GET /api/analytics/export/pdf
     *
     * Generates a fresh PDF from the current KPI data, DOWNLOADS it to
     * the browser, AND [CREATE]s a permanent copy in the database via
     * ReportStorageService so it later appears on the "Generated
     * Reports" page (/reports) and can be re-downloaded or deleted.
     *
     * Note: this is technically a GET that also writes to the database,
     * which is a deliberate simplicity trade-off so the existing
     * "Download PDF Report" button keeps working with a plain link/redirect
     * instead of needing a JavaScript POST request.
     */
    @GetMapping("/export/pdf")
    public ResponseEntity<byte[]> exportPdf() {
        DashboardSummaryDTO summary = analyticsService.getSummary();
        List<DepartmentPerformanceDTO> deptPerformance = analyticsService.getDepartmentPerformance();
        byte[] pdfBytes = pdfExportService.generateAnalyticsReport(summary, deptPerformance);

        // [CREATE] Save a permanent copy so it shows up under "Generated Reports".
        reportStorageService.saveReport(pdfBytes);

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=analytics-report.pdf");

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}
