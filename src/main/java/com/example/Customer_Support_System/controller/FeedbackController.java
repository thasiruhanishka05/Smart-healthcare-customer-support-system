package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.FeedbackCommentRequestDTO;
import com.example.Customer_Support_System.dto.FeedbackCommentResponseDTO;
import com.example.Customer_Support_System.dto.FeedbackRequestDTO;
import com.example.Customer_Support_System.dto.FeedbackResponseDTO;
import com.example.Customer_Support_System.service.FeedbackService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/feedback")
@CrossOrigin(origins = "*")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    public ResponseEntity<FeedbackResponseDTO> createFeedback(
            @RequestBody FeedbackRequestDTO requestDTO,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        FeedbackResponseDTO created = feedbackService.createFeedback(requestDTO, currentUserId);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FeedbackResponseDTO> updateFeedback(
            @PathVariable Long id,
            @RequestBody FeedbackRequestDTO requestDTO,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        FeedbackResponseDTO updated = feedbackService.updateFeedback(id, requestDTO, currentUserId);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/my")
    public ResponseEntity<List<FeedbackResponseDTO>> getMyFeedback(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        List<FeedbackResponseDTO> list = feedbackService.getMyFeedback(currentUserId);
        return ResponseEntity.ok(list);
    }

    @GetMapping("/request/{requestId}")
    public ResponseEntity<FeedbackResponseDTO> getFeedbackByRequest(
            @PathVariable Long requestId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        FeedbackResponseDTO response = feedbackService.getFeedbackByRequestId(requestId, currentUserId);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    public ResponseEntity<List<FeedbackResponseDTO>> getAllFeedback(
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) Integer departmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        List<FeedbackResponseDTO> list = feedbackService.getAllFeedback(rating, departmentId, fromDate, toDate, currentUserId);
        return ResponseEntity.ok(list);
    }

    @PostMapping("/{feedbackId}/comments")
    public ResponseEntity<FeedbackCommentResponseDTO> addComment(
            @PathVariable Long feedbackId,
            @RequestBody FeedbackCommentRequestDTO requestDTO,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        FeedbackCommentResponseDTO comment = feedbackService.addComment(feedbackId, requestDTO, currentUserId);
        return new ResponseEntity<>(comment, HttpStatus.CREATED);
    }

    @GetMapping("/{feedbackId}/comments")
    public ResponseEntity<List<FeedbackCommentResponseDTO>> getComments(
            @PathVariable Long feedbackId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        List<FeedbackCommentResponseDTO> list = feedbackService.getComments(feedbackId, currentUserId);
        return ResponseEntity.ok(list);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFeedback(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        feedbackService.deleteFeedback(id, currentUserId);
        return ResponseEntity.noContent().build();
    }

    @ExceptionHandler(org.springframework.web.server.ResponseStatusException.class)
    public ResponseEntity<java.util.Map<String, Object>> handleResponseStatusException(org.springframework.web.server.ResponseStatusException ex) {
        java.util.Map<String, Object> body = new java.util.HashMap<>();
        body.put("status", ex.getStatusCode().value());
        body.put("message", ex.getReason());
        return new ResponseEntity<>(body, ex.getStatusCode());
    }
}
