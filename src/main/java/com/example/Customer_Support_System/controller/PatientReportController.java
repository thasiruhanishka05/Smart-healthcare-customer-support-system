package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.PatientReportResponseDTO;
import com.example.Customer_Support_System.dto.PatientSearchDTO;
import com.example.Customer_Support_System.service.PatientReportService;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "*")
public class PatientReportController {

    private final PatientReportService patientReportService;

    public PatientReportController(PatientReportService patientReportService) {
        this.patientReportService = patientReportService;
    }

    @PostMapping
    public ResponseEntity<PatientReportResponseDTO> createReport(
            @RequestParam("patientId") Integer patientId,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "serviceRequestId", required = false) Long serviceRequestId,
            @RequestParam("file") MultipartFile file,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        PatientReportResponseDTO created = patientReportService.createReport(
                patientId, title, description, serviceRequestId, file, currentUserId);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<PatientReportResponseDTO> updateReport(
            @PathVariable Long id,
            @RequestParam("title") String title,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        PatientReportResponseDTO updated = patientReportService.updateReport(id, title, description, file, currentUserId);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReport(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        patientReportService.deleteReport(id, currentUserId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/staff")
    public ResponseEntity<List<PatientReportResponseDTO>> getStaffReports(
            @RequestParam(value = "patientId", required = false) Integer patientId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        List<PatientReportResponseDTO> reports = patientReportService.getStaffReports(patientId, currentUserId);
        return ResponseEntity.ok(reports);
    }

    @GetMapping("/my")
    public ResponseEntity<List<PatientReportResponseDTO>> getMyReports(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        List<PatientReportResponseDTO> reports = patientReportService.getMyReports(currentUserId);
        return ResponseEntity.ok(reports);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PatientReportResponseDTO> getReportById(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        PatientReportResponseDTO report = patientReportService.getReportById(id, currentUserId);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadReport(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        PatientReportResponseDTO dto = patientReportService.getReportById(id, currentUserId);
        Resource resource = patientReportService.downloadReport(id, currentUserId);

        String originalName = dto.getFileName() != null ? dto.getFileName() : "report.pdf";
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(originalName, StandardCharsets.UTF_8)
                .build();

        MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
        if (dto.getFileType() != null && !dto.getFileType().isBlank()) {
            try {
                mediaType = MediaType.parseMediaType(dto.getFileType());
            } catch (Exception ignored) {}
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(mediaType)
                .body(resource);
    }

    @GetMapping("/patients/search")
    public ResponseEntity<List<PatientSearchDTO>> searchPatients(
            @RequestParam(value = "q", required = false) String q,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        List<PatientSearchDTO> patients = patientReportService.searchPatients(q, currentUserId);
        return ResponseEntity.ok(patients);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", ex.getStatusCode().value());
        body.put("message", ex.getReason());
        return new ResponseEntity<>(body, ex.getStatusCode());
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> handleMaxUploadSizeExceeded(org.springframework.web.multipart.MaxUploadSizeExceededException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", 400);
        body.put("message", "File size exceeds the 10 MB limit.");
        return new ResponseEntity<>(body, HttpStatus.BAD_REQUEST);
    }
}
