package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.TicketAttachmentDTO;
import com.example.Customer_Support_System.dto.TicketDTO;
import com.example.Customer_Support_System.dto.TicketUpdateDTO;
import com.example.Customer_Support_System.service.TicketService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.example.Customer_Support_System.repository.DepartmentRepository;
import com.example.Customer_Support_System.repository.TicketCategoryRepository;
import com.example.Customer_Support_System.repository.TicketPriorityRepository;
import com.example.Customer_Support_System.repository.TicketStatusRepository;

@RestController
@RequestMapping({"/api/tickets", "/api/requests"})
@CrossOrigin(origins = "*") // dev-only: lets the static frontend call this API from any origin/port
public class TicketController {

    private final TicketService ticketService;
    private final DepartmentRepository departmentRepository;
    private final TicketCategoryRepository ticketCategoryRepository;
    private final TicketPriorityRepository ticketPriorityRepository;
    private final TicketStatusRepository ticketStatusRepository;

    public TicketController(
            TicketService ticketService,
            DepartmentRepository departmentRepository,
            TicketCategoryRepository ticketCategoryRepository,
            TicketPriorityRepository ticketPriorityRepository,
            TicketStatusRepository ticketStatusRepository) {
        this.ticketService = ticketService;
        this.departmentRepository = departmentRepository;
        this.ticketCategoryRepository = ticketCategoryRepository;
        this.ticketPriorityRepository = ticketPriorityRepository;
        this.ticketStatusRepository = ticketStatusRepository;
    }

    @GetMapping("/reference-data")
    public ResponseEntity<Map<String, Object>> getReferenceData() {
        Map<String, Object> data = new HashMap<>();
        data.put("departments", departmentRepository.findAll());
        data.put("categories", ticketCategoryRepository.findAll());
        data.put("priorities", ticketPriorityRepository.findAll());
        data.put("statuses", ticketStatusRepository.findAll());
        return ResponseEntity.ok(data);
    }

    // Create a new case
    @PostMapping
    public ResponseEntity<TicketDTO> createCase(
            @RequestBody TicketDTO ticketDTO,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        TicketDTO created = (currentUserId != null)
                ? ticketService.createCase(ticketDTO, currentUserId)
                : ticketService.createCase(ticketDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    public ResponseEntity<TicketDTO> createCase(TicketDTO ticketDTO) {
        return createCase(ticketDTO, null);
    }

    // Get one ticket by ID
    @GetMapping("/{ticketId}")
    public ResponseEntity<TicketDTO> getTicketById(
            @PathVariable Integer ticketId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        TicketDTO ticket = (currentUserId != null)
                ? ticketService.getTicketById(ticketId, currentUserId)
                : ticketService.getTicketById(ticketId);
        return ResponseEntity.ok(ticket);
    }

    public ResponseEntity<TicketDTO> getTicketById(Integer ticketId) {
        return getTicketById(ticketId, null);
    }

    // Get all tickets (filtered by user role when X-User-Id is provided)
    @GetMapping
    public ResponseEntity<List<TicketDTO>> getAllTickets(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        List<TicketDTO> tickets = (currentUserId != null)
                ? ticketService.getAllTickets(currentUserId)
                : ticketService.getAllTickets();
        return ResponseEntity.ok(tickets);
    }

    public ResponseEntity<List<TicketDTO>> getAllTickets() {
        return getAllTickets(null);
    }

    // Get a patient's case history
    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<TicketDTO>> getTicketsByPatient(
            @PathVariable Integer patientId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        List<TicketDTO> tickets = (currentUserId != null)
                ? ticketService.getTicketsByPatient(patientId, currentUserId)
                : ticketService.getTicketsByPatient(patientId);
        return ResponseEntity.ok(tickets);
    }

    public ResponseEntity<List<TicketDTO>> getTicketsByPatient(Integer patientId) {
        return getTicketsByPatient(patientId, null);
    }

    // Update case details (Patient / Staff) - supports PUT and PATCH (Task 1)
    @RequestMapping(value = "/{ticketId}", method = {RequestMethod.PUT, RequestMethod.PATCH})
    public ResponseEntity<TicketDTO> updateCase(
            @PathVariable Integer ticketId,
            @RequestBody TicketDTO ticketDTO,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(ticketService.updateCase(ticketId, ticketDTO, currentUserId));
    }

    public ResponseEntity<TicketDTO> updateCase(Integer ticketId, TicketDTO ticketDTO) {
        return updateCase(ticketId, ticketDTO, null);
    }

    // Soft-delete case (Patient / Staff)
    @DeleteMapping("/{ticketId}")
    public ResponseEntity<Map<String, String>> deleteCase(
            @PathVariable Integer ticketId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        ticketService.deleteCase(ticketId, currentUserId);
        Map<String, String> body = new HashMap<>();
        body.put("message", "Ticket REQ-" + ticketId + " deleted successfully.");
        return ResponseEntity.ok(body);
    }

    public ResponseEntity<Map<String, String>> deleteCase(Integer ticketId) {
        return deleteCase(ticketId, null);
    }

    // Categorize an existing case
    @PatchMapping("/{ticketId}/category")
    public ResponseEntity<TicketDTO> categorizeCase(
            @PathVariable Integer ticketId,
            @RequestParam Integer categoryId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        TicketDTO dto = (currentUserId != null)
                ? ticketService.categorizeCase(ticketId, categoryId, currentUserId)
                : ticketService.categorizeCase(ticketId, categoryId);
        return ResponseEntity.ok(dto);
    }

    public ResponseEntity<TicketDTO> categorizeCase(Integer ticketId, Integer categoryId) {
        return categorizeCase(ticketId, categoryId, null);
    }

    // Set/change priority
    @PatchMapping("/{ticketId}/priority")
    public ResponseEntity<TicketDTO> setPriority(
            @PathVariable Integer ticketId,
            @RequestParam Integer priorityId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        TicketDTO dto = (currentUserId != null)
                ? ticketService.setPriority(ticketId, priorityId, currentUserId)
                : ticketService.setPriority(ticketId, priorityId);
        return ResponseEntity.ok(dto);
    }

    public ResponseEntity<TicketDTO> setPriority(Integer ticketId, Integer priorityId) {
        return setPriority(ticketId, priorityId, null);
    }

    // Update status (track/change case status - Staff only)
    @PatchMapping("/{ticketId}/status")
    public ResponseEntity<TicketDTO> updateStatus(
            @PathVariable Integer ticketId,
            @RequestParam(required = false) Integer statusId,
            @RequestParam(required = false) String statusName,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        TicketDTO dto;
        if (statusName != null && !statusName.trim().isEmpty()) {
            dto = (currentUserId != null)
                    ? ticketService.updateStatus(ticketId, statusId, statusName, currentUserId)
                    : ticketService.updateStatus(ticketId, statusId, statusName, null);
        } else if (currentUserId != null) {
            dto = ticketService.updateStatus(ticketId, statusId, currentUserId);
        } else {
            dto = ticketService.updateStatus(ticketId, statusId);
        }
        return ResponseEntity.ok(dto);
    }

    public ResponseEntity<TicketDTO> updateStatus(Integer ticketId, Integer statusId) {
        return updateStatus(ticketId, statusId, null, null);
    }

    // Resolve a ticket with a resolution message (Staff only)
    @PatchMapping("/{ticketId}/resolve")
    public ResponseEntity<TicketDTO> resolveTicket(
            @PathVariable Integer ticketId,
            @RequestParam String resolution,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(ticketService.resolveTicket(ticketId, resolution, currentUserId));
    }

    // Assign staff to ticket (Staff only)
    @PostMapping("/{ticketId}/assign")
    public ResponseEntity<TicketDTO> assignStaff(
            @PathVariable Integer ticketId,
            @RequestParam Integer staffId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(ticketService.assignStaff(ticketId, staffId, currentUserId));
    }

    public ResponseEntity<TicketDTO> assignStaff(Integer ticketId, Integer staffId) {
        return assignStaff(ticketId, staffId, null);
    }

    // Escalate a case
    @PostMapping("/{ticketId}/escalate")
    public ResponseEntity<TicketDTO> escalateCase(
            @PathVariable Integer ticketId,
            @RequestParam Integer escalatedToUserId,
            @RequestParam String reason,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        TicketDTO dto = (currentUserId != null)
                ? ticketService.escalateCase(ticketId, escalatedToUserId, reason, currentUserId)
                : ticketService.escalateCase(ticketId, escalatedToUserId, reason);
        return ResponseEntity.ok(dto);
    }

    public ResponseEntity<TicketDTO> escalateCase(Integer ticketId, Integer escalatedToUserId, String reason) {
        return escalateCase(ticketId, escalatedToUserId, reason, null);
    }

    // Reopen a closed/resolved case
    @PostMapping("/{ticketId}/reopen")
    public ResponseEntity<TicketDTO> reopenCase(
            @PathVariable Integer ticketId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        TicketDTO dto = (currentUserId != null)
                ? ticketService.reopenCase(ticketId, currentUserId)
                : ticketService.reopenCase(ticketId);
        return ResponseEntity.ok(dto);
    }

    public ResponseEntity<TicketDTO> reopenCase(Integer ticketId) {
        return reopenCase(ticketId, null);
    }

    // Add note or patient update
    @PostMapping("/{ticketId}/notes")
    public ResponseEntity<TicketUpdateDTO> addNote(
            @PathVariable Integer ticketId,
            @RequestBody Map<String, Object> payload,

               @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        String message = (String) payload.get("message");
        Boolean isInternal = payload.get("isInternal") instanceof Boolean ? (Boolean) payload.get("isInternal") : false;
        TicketUpdateDTO note = ticketService.addNote(ticketId, message, isInternal != null && isInternal, currentUserId);
        return new ResponseEntity<>(note, HttpStatus.CREATED);
    }

    // Add attachment / upload supporting document
    @PostMapping(value = "/{ticketId}/attachments")
    public ResponseEntity<TicketAttachmentDTO> uploadAttachment(
            @PathVariable Integer ticketId,
            @RequestParam(value = "file", required = false) MultipartFile file,
            @RequestParam(value = "fileName", required = false) String customFileName,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        String fileName = customFileName;
        String fileType = "application/octet-stream";
        Long fileSize = 0L;

        if (file != null && !file.isEmpty()) {
            fileName = file.getOriginalFilename();
            fileType = file.getContentType();
            fileSize = file.getSize();
            try {
                java.nio.file.Path baseDir = java.nio.file.Paths.get("uploads/attachments").toAbsolutePath().normalize();
                if (!java.nio.file.Files.exists(baseDir)) {
                    java.nio.file.Files.createDirectories(baseDir);
                }
                String sanitized = fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
                java.nio.file.Path target = baseDir.resolve(sanitized).normalize();
                if (target.startsWith(baseDir)) {
                    java.nio.file.Files.copy(file.getInputStream(), target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (Exception ignored) {}
        } else if (fileName == null || fileName.trim().isEmpty()) {
            fileName = "document_" + System.currentTimeMillis() + ".pdf";
        }

        TicketAttachmentDTO attachment = ticketService.addAttachment(ticketId, fileName, fileType, fileSize, null, currentUserId);
        return new ResponseEntity<>(attachment, HttpStatus.CREATED);
    }

    // Download attachment (Task 2)
    @GetMapping("/{ticketId}/attachments/{attachmentId}/download")
    public ResponseEntity<org.springframework.core.io.Resource> downloadAttachment(
            @PathVariable Integer ticketId,
            @PathVariable Integer attachmentId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        com.example.Customer_Support_System.entity.TicketAttachment meta = ticketService.getAttachmentMetadata(ticketId, attachmentId, currentUserId);
        org.springframework.core.io.Resource resource = ticketService.downloadAttachment(ticketId, attachmentId, currentUserId);

        String contentType = meta.getFileType() != null ? meta.getFileType() : "application/octet-stream";
        String cleanFileName = meta.getFileName() != null ? meta.getFileName().replace("\"", "").trim() : "attachment_" + attachmentId;

        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType(contentType))
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + cleanFileName + "\"")
                .body(resource);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", ex.getStatusCode().value());
        body.put("message", ex.getReason());
        return new ResponseEntity<>(body, ex.getStatusCode());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpectedException(Exception ex) {
        ex.printStackTrace();
        Map<String, Object> body = new HashMap<>();
        body.put("status", HttpStatus.INTERNAL_SERVER_ERROR.value());
        body.put("error", "Internal Server Error");
        body.put("message", ex.getMessage() != null && !ex.getMessage().isBlank()
                ? ex.getMessage()
                : "An unexpected error occurred while processing the request.");
        return new ResponseEntity<>(body, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}