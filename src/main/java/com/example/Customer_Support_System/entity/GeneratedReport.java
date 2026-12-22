package com.example.Customer_Support_System.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * Represents one PDF report that has been generated and saved.
 *
 * Every time someone clicks "Download PDF Report" on the dashboard,
 * a new row is created here holding the actual PDF bytes, so it can
 * be re-downloaded or deleted later from the "Generated Reports" page,
 * without needing to regenerate it from live data.
 */
@Entity
@Table(name = "generated_reports")
public class GeneratedReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private LocalDateTime generatedAt;

    @Column(nullable = false)
    private long fileSizeBytes;

    // Stores the actual PDF file as binary data inside the database.
    // LONGBLOB (up to 4GB) is used instead of the smaller default BLOB
    // so larger reports never get silently truncated.
    @Lob
    @Column(nullable = false, columnDefinition = "LONGBLOB")
    private byte[] pdfData;

    public GeneratedReport() {
    }

    public GeneratedReport(String fileName, LocalDateTime generatedAt, long fileSizeBytes, byte[] pdfData) {
        this.fileName = fileName;
        this.generatedAt = generatedAt;
        this.fileSizeBytes = fileSizeBytes;
        this.pdfData = pdfData;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(LocalDateTime generatedAt) {
        this.generatedAt = generatedAt;
    }

    public long getFileSizeBytes() {
        return fileSizeBytes;
    }

    public void setFileSizeBytes(long fileSizeBytes) {
        this.fileSizeBytes = fileSizeBytes;
    }

    public byte[] getPdfData() {
        return pdfData;
    }

    public void setPdfData(byte[] pdfData) {
        this.pdfData = pdfData;
    }
}
