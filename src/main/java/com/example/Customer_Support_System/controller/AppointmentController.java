package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.AppointmentDTO;
import com.example.Customer_Support_System.service.AppointmentService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
@CrossOrigin(origins = "*")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<AppointmentDTO> bookAppointment(
            @RequestBody AppointmentDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        AppointmentDTO created = (currentUserId != null)
                ? appointmentService.bookAppointment(dto, currentUserId)
                : appointmentService.bookAppointment(dto, null);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AppointmentDTO> getAppointmentById(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(appointmentService.getAppointmentById(id, currentUserId));
    }

    @GetMapping
    public ResponseEntity<List<AppointmentDTO>> getAllAppointments(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(appointmentService.getAllAppointments(currentUserId));
    }

    @GetMapping("/patient/{patientId}")
    public ResponseEntity<List<AppointmentDTO>> getAppointmentsByPatient(
            @PathVariable Integer patientId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(appointmentService.getAppointmentsByPatient(patientId, currentUserId));
    }
    
    @GetMapping("/patient/{patientId}/upcoming")
    public ResponseEntity<List<AppointmentDTO>> getUpcomingByPatient(
            @PathVariable Integer patientId) {
        return ResponseEntity.ok(appointmentService.getUpcomingByPatient(patientId));
    }

    @GetMapping("/daily")
    public ResponseEntity<List<AppointmentDTO>> getDailyAppointments(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(appointmentService.getDailyAppointments(date));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<AppointmentDTO> updateStatus(
            @PathVariable Integer id,
            @RequestParam String status,
            @RequestParam(required = false) String notes,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(appointmentService.updateStatus(id, status, notes, currentUserId));
    }

    @PutMapping("/{id}/reschedule")
    public ResponseEntity<AppointmentDTO> rescheduleAppointment(
            @PathVariable Integer id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate newDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime newTime,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(appointmentService.rescheduleAppointment(id, newDate, newTime, currentUserId));
    }

    @GetMapping("/doctor/{doctorId}/slots")
    public ResponseEntity<List<LocalTime>> getAvailableSlots(
            @PathVariable Integer doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(appointmentService.getAvailableSlots(doctorId, date));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AppointmentDTO> updateAppointment(
            @PathVariable Integer id,
            @RequestBody AppointmentDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(appointmentService.updateAppointment(id, dto, currentUserId));
    }

    @PostMapping("/{id}/payment-slip")
    public ResponseEntity<AppointmentDTO> uploadPaymentSlip(
            @PathVariable Integer id,
            @RequestParam("file") org.springframework.web.multipart.MultipartFile file,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(appointmentService.uploadPaymentSlip(id, file, currentUserId));
    }

    // Download payment slip (Task 3)
    @GetMapping("/{id}/payment-slip/download")
    public ResponseEntity<org.springframework.core.io.Resource> downloadPaymentSlip(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        String filename = appointmentService.getPaymentSlipFilename(id, currentUserId);
        org.springframework.core.io.Resource resource = appointmentService.downloadPaymentSlip(id, currentUserId);

        String contentType = filename.toLowerCase().endsWith(".pdf") ? "application/pdf"
                : (filename.toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg");

        return ResponseEntity.ok()
                .contentType(org.springframework.http.MediaType.parseMediaType(contentType))
                .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename.replace("\"", "") + "\"")
                .body(resource);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAppointment(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        appointmentService.deleteAppointment(id, currentUserId);
        Map<String, String> body = new HashMap<>();
        body.put("message", "Appointment " + id + " deleted successfully.");
        return ResponseEntity.ok(body);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatusException(ResponseStatusException ex) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", ex.getStatusCode().value());
        body.put("message", ex.getReason());
        return new ResponseEntity<>(body, ex.getStatusCode());
    }
}
