package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.ConversationDTO;
import com.example.Customer_Support_System.dto.MessageDTO;
import com.example.Customer_Support_System.service.ConversationService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/conversations")
@CrossOrigin(origins = "*")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @PostMapping
    public ResponseEntity<ConversationDTO> createConversation(
            @RequestParam String subject,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return new ResponseEntity<>(conversationService.createConversation(subject, currentUserId), HttpStatus.CREATED);
    }

    @PostMapping("/staff/{staffId}")
    public ResponseEntity<ConversationDTO> startConversationWithStaff(
            @PathVariable Integer staffId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return new ResponseEntity<>(conversationService.startConversationWithStaff(staffId, currentUserId), HttpStatus.CREATED);
    }

    @GetMapping
    public ResponseEntity<List<ConversationDTO>> getConversations(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(conversationService.getConversations(currentUserId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConversationDTO> getConversationById(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(conversationService.getConversationById(id, currentUserId));
    }

    @PostMapping("/{id}/messages")
    public ResponseEntity<MessageDTO> sendMessage(
            @PathVariable Integer id,
            @RequestParam String content,
            @RequestParam(required = false, defaultValue = "false") Boolean isInternalNote,
            @RequestParam(required = false) MultipartFile file,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return new ResponseEntity<>(
                conversationService.sendMessage(id, content, isInternalNote, file, currentUserId),
                HttpStatus.CREATED
        );
    }

    /** Polling endpoint: returns messages sent after the given ISO-8601 timestamp. */
    @GetMapping("/{id}/messages")
    public ResponseEntity<List<MessageDTO>> getMessages(
            @PathVariable Integer id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime since,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(conversationService.getMessagesSince(id, since, currentUserId));
    }

    @PutMapping("/messages/{msgId}")
    public ResponseEntity<MessageDTO> updateMessage(
            @PathVariable Integer msgId,
            @RequestParam(required = false) String content,
            @RequestBody(required = false) Map<String, String> body,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        String newContent = content;
        if ((newContent == null || newContent.trim().isEmpty()) && body != null) {
            newContent = body.get("content");
        }
        return ResponseEntity.ok(conversationService.updateMessage(msgId, newContent, currentUserId));
    }

    @DeleteMapping("/messages/{msgId}")
    public ResponseEntity<Map<String, String>> deleteMessage(
            @PathVariable Integer msgId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        conversationService.deleteMessage(msgId, currentUserId);
        Map<String, String> body = new HashMap<>();
        body.put("message", "Message " + msgId + " deleted successfully.");
        return ResponseEntity.ok(body);
    }

    @PatchMapping("/{id}/link-ticket")
    public ResponseEntity<ConversationDTO> linkTicket(
            @PathVariable Integer id,
            @RequestParam Integer ticketId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(conversationService.linkTicket(id, ticketId, currentUserId));
    }

    /** Staff: assign this conversation to a specific staff member. */
    @PatchMapping("/{id}/assign")
    public ResponseEntity<ConversationDTO> assignStaff(
            @PathVariable Integer id,
            @RequestParam Integer staffId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(conversationService.assignStaff(id, staffId, currentUserId));
    }

    @PatchMapping("/{id}/close")
    public ResponseEntity<ConversationDTO> closeConversation(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(conversationService.closeConversation(id, currentUserId));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ConversationDTO> updateConversation(
            @PathVariable Integer id,
            @RequestBody ConversationDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        return ResponseEntity.ok(conversationService.updateConversation(id, dto, currentUserId));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteConversation(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        conversationService.deleteConversation(id, currentUserId);
        Map<String, String> body = new HashMap<>();
        body.put("message", "Conversation " + id + " deleted successfully.");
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
