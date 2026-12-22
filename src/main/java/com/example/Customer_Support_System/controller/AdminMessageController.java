package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.ConversationDTO;
import com.example.Customer_Support_System.dto.MessageDTO;
import com.example.Customer_Support_System.entity.Conversation;
import com.example.Customer_Support_System.entity.Message;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.ConversationRepository;
import com.example.Customer_Support_System.repository.MessageRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import com.example.Customer_Support_System.service.ConversationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@RestController
@RequestMapping("/api/admin/messages")
@CrossOrigin(origins = "*")
public class AdminMessageController {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final ConversationService conversationService;

    public AdminMessageController(ConversationRepository conversationRepository,
                                  MessageRepository messageRepository,
                                  UserRepository userRepository,
                                  ConversationService conversationService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.conversationService = conversationService;
    }

    private User requireAdmin(Integer currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));
        if (user.getRole() != User.Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: Admin role required.");
        }
        return user;
    }

    /**
     * List all conversations/messages addressed to or monitorable by admin.
     * Includes sender name, subject/preview, date, and unread indicator.
     */
    @GetMapping("/conversations")
    public ResponseEntity<List<Map<String, Object>>> getAdminConversations(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        User admin = requireAdmin(currentUserId);

        List<Conversation> convs = conversationRepository.findAllByOrderByUpdatedAtDesc();
        List<Map<String, Object>> result = new ArrayList<>();

        for (Conversation c : convs) {
            Map<String, Object> map = new HashMap<>();
            map.put("conversationId", c.getConversationId());
            map.put("subject", c.getSubject());
            map.put("status", c.getStatus() != null ? c.getStatus().name() : "OPEN");
            map.put("updatedAt", c.getUpdatedAt() != null ? c.getUpdatedAt().toString() : (c.getCreatedAt() != null ? c.getCreatedAt().toString() : ""));

            String senderName = "Unknown Sender";
            Integer senderId = null;
            if (c.getPatient() != null) {
                senderId = c.getPatient().getPatientId();
                if (c.getPatient().getUser() != null) {
                    senderName = (c.getPatient().getUser().getFirstName() + " " + c.getPatient().getUser().getLastName()).trim();
                } else if (c.getPatient().getContactName() != null) {
                    senderName = c.getPatient().getContactName();
                } else {
                    senderName = "Patient #" + c.getPatient().getPatientId();
                }
            }
            map.put("senderName", senderName);
            map.put("senderId", senderId);

            List<Message> msgs = messageRepository.findAllMessagesByConversation(c.getConversationId());
            long unread = msgs.stream()
                    .filter(m -> Boolean.FALSE.equals(m.getReadStatus()) && (m.getSender() == null || !m.getSender().getUserId().equals(admin.getUserId())))
                    .count();
            map.put("unreadCount", unread);
            map.put("hasUnread", unread > 0);

            if (!msgs.isEmpty()) {
                Message last = msgs.get(msgs.size() - 1);
                String preview = last.getContent();
                map.put("preview", preview != null && preview.length() > 60 ? preview.substring(0, 60) + "..." : preview);
                map.put("lastSenderName", last.getSenderName() != null ? last.getSenderName() : (last.getSender() != null ? last.getSender().getFirstName() : "User"));
                map.put("lastSentAt", last.getSentAt() != null ? last.getSentAt().toString() : "");
            } else {
                map.put("preview", "No messages yet");
                map.put("lastSenderName", senderName);
                map.put("lastSentAt", map.get("updatedAt"));
            }

            result.add(map);
        }

        return ResponseEntity.ok(result);
    }

    /**
     * Get full conversation thread for admin view.
     */
    @GetMapping("/conversations/{id}")
    public ResponseEntity<ConversationDTO> getAdminConversationThread(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdmin(currentUserId);
        ConversationDTO dto = conversationService.getConversationById(id, currentUserId);
        return ResponseEntity.ok(dto);
    }

    /**
     * Send admin reply to conversation. Visible to original sender.
     */
    @PostMapping("/conversations/{id}/reply")
    public ResponseEntity<MessageDTO> replyToConversation(
            @PathVariable Integer id,
            @RequestBody Map<String, String> body,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdmin(currentUserId);

        String content = body != null ? (body.get("content") != null ? body.get("content") : body.get("message")) : null;
        if (content == null || content.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Reply message cannot be empty.");
        }

        MessageDTO created = conversationService.sendMessage(id, content.trim(), false, null, currentUserId);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    /**
     * Mark all messages in a conversation as read.
     */
    @RequestMapping(value = "/conversations/{id}/read", method = {RequestMethod.PATCH, RequestMethod.PUT, RequestMethod.POST})
    @Transactional
    public ResponseEntity<Map<String, Object>> markAsRead(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        User admin = requireAdmin(currentUserId);

        List<Message> msgs = messageRepository.findAllMessagesByConversation(id);
        for (Message m : msgs) {
            if (m.getSender() == null || !m.getSender().getUserId().equals(admin.getUserId())) {
                m.setReadStatus(true);
            }
        }
        messageRepository.saveAll(msgs);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("conversationId", id);
        resp.put("message", "Conversation marked as read.");
        return ResponseEntity.ok(resp);
    }
}
