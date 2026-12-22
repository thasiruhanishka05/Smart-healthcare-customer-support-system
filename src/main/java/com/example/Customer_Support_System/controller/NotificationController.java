package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.NotificationDTO;
import com.example.Customer_Support_System.entity.Notification;
import com.example.Customer_Support_System.repository.NotificationRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/notifications")
@CrossOrigin(origins = "*")
public class NotificationController {

    private final NotificationRepository notificationRepository;

    public NotificationController(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @GetMapping
    public ResponseEntity<List<NotificationDTO>> getNotifications(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId,
            @RequestParam(required = false, defaultValue = "false") Boolean unreadOnly) {
        
        if (currentUserId == null) return ResponseEntity.status(401).build();

        List<Notification> list = Boolean.TRUE.equals(unreadOnly)
                ? notificationRepository.findByRecipientUserIdAndIsReadFalseOrderByCreatedAtDesc(currentUserId)
                : notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(currentUserId);

        List<NotificationDTO> dtos = list.stream().map(this::mapToDTO).collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }
    
    @GetMapping("/unread-count")
    public ResponseEntity<Long> getUnreadCount(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        if (currentUserId == null) return ResponseEntity.status(401).build();
        return ResponseEntity.ok(notificationRepository.countByRecipientUserIdAndIsReadFalse(currentUserId));
    }

    @PatchMapping("/{id}/read")
    @Transactional
    public ResponseEntity<Void> markAsRead(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        
        notificationRepository.findById(id).ifPresent(n -> {
            if (n.getRecipient().getUserId().equals(currentUserId)) {
                n.setIsRead(true);
                notificationRepository.save(n);
            }
        });
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/read-all")
    @Transactional
    public ResponseEntity<Void> markAllAsRead(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        if (currentUserId != null) {
            notificationRepository.markAllReadForUser(currentUserId);
        }
        return ResponseEntity.ok().build();
    }

    private NotificationDTO mapToDTO(Notification n) {
        NotificationDTO dto = new NotificationDTO();
        dto.setNotificationId(n.getNotificationId());
        dto.setRecipientId(n.getRecipient().getUserId());
        dto.setType(n.getType());
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setIsRead(n.getIsRead());
        dto.setRelatedEntityType(n.getRelatedEntityType());
        dto.setRelatedEntityId(n.getRelatedEntityId());
        dto.setCreatedAt(n.getCreatedAt());
        return dto;
    }
}
