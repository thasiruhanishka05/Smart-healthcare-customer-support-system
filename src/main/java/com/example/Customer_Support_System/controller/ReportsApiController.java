package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.GeneratedReportDTO;
import com.example.Customer_Support_System.entity.GeneratedReport;
import com.example.Customer_Support_System.service.ReportStorageService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * REST API for the "Generated Reports" library.
 *
 * Unlike AnalyticsController (read-only), this controller performs
 * real CREATE, READ and DELETE operations:
 *
 *   READ   - GET  /api/reports            list every saved report
 *   READ   - GET  /api/reports/{id}/download   re-download one report
 *   DELETE - DELETE /api/reports/{id}      permanently remove one report
 *
 * (CREATE happens over in AnalyticsController.exportPdf(), the moment
 * a new PDF is generated - see the note there.)
 */
@RestController
@RequestMapping("/api/generated-reports")
public class ReportsApiController {

    private final ReportStorageService reportStorageService;

    public ReportsApiController(ReportStorageService reportStorageService) {
        this.reportStorageService = reportStorageService;
    }

    /**
     * [READ] Returns every saved report as a list, newest first.
     * Used by the "Generated Reports" page to build its table.
     */
    @GetMapping
    public List<GeneratedReportDTO> listReports() {
        return reportStorageService.listReports();
    }

    /**
     * [READ] Downloads one previously-saved PDF by its id.
     * Returns 404 if that report no longer exists (e.g. already deleted).
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadReport(@PathVariable Long id) {
        GeneratedReport report = reportStorageService.getReportOrThrow(id);

        HttpHeaders headers = new HttpHeaders();
        headers.add(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + report.getFileName());

        return ResponseEntity.ok()
                .headers(headers)
                .contentType(MediaType.APPLICATION_PDF)
                .body(report.getPdfData());
    }

    /**
     * [DELETE] Permanently removes one saved report.
     * Lets users clear out old PDFs from the "Generated Reports" page.
     * Returns 404 if that report was already deleted.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReport(@PathVariable Long id) {
        reportStorageService.deleteReport(id);
        return ResponseEntity.noContent().build();
    }
}
