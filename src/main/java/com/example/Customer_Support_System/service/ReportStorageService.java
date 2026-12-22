package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.GeneratedReportDTO;
import com.example.Customer_Support_System.entity.GeneratedReport;
import com.example.Customer_Support_System.repository.GeneratedReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Manages the library of previously-generated PDF reports.
 *
 * This is where the actual CREATE, READ and DELETE operations for the
 * "Generated Reports" feature live. Unlike AnalyticsService (which is
 * read-only), this service genuinely writes to and deletes from the
 * database.
 */
@Service
public class ReportStorageService {

    private final GeneratedReportRepository generatedReportRepository;

    public ReportStorageService(GeneratedReportRepository generatedReportRepository) {
        this.generatedReportRepository = generatedReportRepository;
    }

    /**
     * [CREATE] Saves a newly generated PDF so it can be found later
     * on the "Generated Reports" page.
     *
     * Called automatically every time someone downloads the analytics
     * PDF from the dashboard.
     *
     * @param pdfBytes the raw PDF file produced by PdfExportService
     * @return a lightweight summary of the saved report
     */
    public GeneratedReportDTO saveReport(byte[] pdfBytes) {
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss"));
        String fileName = "analytics-report-" + timestamp + ".pdf";

        GeneratedReport report = new GeneratedReport(
                fileName,
                LocalDateTime.now(),
                pdfBytes.length,
                pdfBytes
        );

        // save() inserts a new row because this entity has no id yet.
        GeneratedReport saved = generatedReportRepository.save(report);
        return toDto(saved);
    }

    /**
     * [READ] Lists every saved report, most recent first.
     * Used to populate the "Generated Reports" table.
     */
    public List<GeneratedReportDTO> listReports() {
        return generatedReportRepository.findAllByOrderByGeneratedAtDesc()
                .stream()
                .map(this::toDto)
                .toList();
    }

    /**
     * [READ] Fetches one full report (including its PDF bytes) so it
     * can be re-downloaded.
     *
     * @throws ResponseStatusException with 404 if no report exists with that id
     */
    public GeneratedReport getReportOrThrow(Long id) {
        return generatedReportRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "No report found with id " + id));
    }

    /**
     * [DELETE] Permanently removes a saved report.
     * Used by the Delete button on the "Generated Reports" page,
     * to let users clean up old PDFs they no longer need.
     *
     * @throws ResponseStatusException with 404 if no report exists with that id
     */
    public void deleteReport(Long id) {
        if (!generatedReportRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No report found with id " + id);
        }
        generatedReportRepository.deleteById(id);
    }

    /**
     * Converts the full entity (with PDF bytes) into the lighter DTO
     * used for list views, so large binary data isn't sent unnecessarily.
     */
    private GeneratedReportDTO toDto(GeneratedReport report) {
        return new GeneratedReportDTO(
                report.getId(),
                report.getFileName(),
                report.getGeneratedAt(),
                report.getFileSizeBytes()
        );
    }
}
