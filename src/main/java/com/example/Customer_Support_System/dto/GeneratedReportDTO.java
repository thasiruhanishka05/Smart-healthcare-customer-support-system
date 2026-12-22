package com.example.Customer_Support_System.dto;

import java.time.LocalDateTime;

/**
 * Lightweight view of a saved report, used for the list page.
 * Deliberately excludes the raw PDF bytes (pdfData) - those are only
 * sent when someone actually clicks Download, not on every page load.
 */
public record GeneratedReportDTO(
        Long id,
        String fileName,
        LocalDateTime generatedAt,
        long fileSizeBytes
) {
}
