package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.entity.Notification;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.NotificationRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Central notification service — all modules should use this to fire notifications
 * rather than directly touching NotificationRepository.
 */
@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    /**
     * Send a notification to a specific user.
     *
     * @param recipientUserId Target user's ID
     * @param type            Short event code, e.g. APPOINTMENT_BOOKED, CASE_ASSIGNED
     * @param title           Short headline shown in the notification bell
     * @param message         Detailed message body
     * @param entityType      Related entity type, e.g. TICKET, APPOINTMENT, CONVERSATION
     * @param entityId        Related entity primary key (nullable)
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void send(Integer recipientUserId, String type, String title, String message,
                     String entityType, Integer entityId) {
        if (recipientUserId == null) return;
        Optional<User> recipientOpt = userRepository.findById(recipientUserId);
        if (recipientOpt.isEmpty()) return;

        Notification n = new Notification();
        n.setRecipient(recipientOpt.get());
        n.setType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setIsRead(false);
        n.setRelatedEntityType(entityType);
        n.setRelatedEntityId(entityId);
        n.setCreatedAt(LocalDateTime.now());
        notificationRepository.save(n);
    }

    /**
     * Broadcast the same notification to multiple users (e.g., all staff in a department).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void broadcast(List<Integer> recipientUserIds, String type, String title, String message,
                          String entityType, Integer entityId) {
        if (recipientUserIds == null || recipientUserIds.isEmpty()) return;
        for (Integer uid : recipientUserIds) {
            send(uid, type, title, message, entityType, entityId);
        }
    }

    // ---- Convenience factory methods for common notification types ----

    public void appointmentBooked(Integer patientUserId, Integer appointmentId, String doctorName, String dateTime) {
        send(patientUserId,
                "APPOINTMENT_BOOKED",
                "Appointment Booked",
                "Your appointment with " + doctorName + " on " + dateTime + " has been booked and is pending confirmation.",
                "APPOINTMENT", appointmentId);
    }

    public void appointmentConfirmed(Integer patientUserId, Integer appointmentId, String doctorName, String dateTime) {
        send(patientUserId,
                "APPOINTMENT_CONFIRMED",
                "Appointment Confirmed",
                "Your appointment with " + doctorName + " on " + dateTime + " has been confirmed.",
                "APPOINTMENT", appointmentId);
    }

    public void appointmentCancelled(Integer patientUserId, Integer appointmentId, String reason) {
        send(patientUserId,
                "APPOINTMENT_CANCELLED",
                "Appointment Cancelled",
                "Your appointment has been cancelled." + (reason != null && !reason.isBlank() ? " Reason: " + reason : ""),
                "APPOINTMENT", appointmentId);
    }

    public void appointmentRescheduled(Integer patientUserId, Integer appointmentId, String newDateTime) {
        send(patientUserId,
                "APPOINTMENT_RESCHEDULED",
                "Appointment Rescheduled",
                "Your appointment has been rescheduled to " + newDateTime + ".",
                "APPOINTMENT", appointmentId);
    }

    public void caseAssigned(Integer patientUserId, Integer ticketId, String caseSubject, String staffName) {
        send(patientUserId,
                "CASE_ASSIGNED",
                "Case Assigned",
                "Your case \"" + caseSubject + "\" has been assigned to " + staffName + ".",
                "TICKET", ticketId);
    }

    public void caseStatusChanged(Integer patientUserId, Integer ticketId, String caseSubject, String newStatus) {
        send(patientUserId,
                "CASE_STATUS_CHANGED",
                "Case Status Updated",
                "Your case \"" + caseSubject + "\" status changed to: " + newStatus + ".",
                "TICKET", ticketId);
    }

    public void newMessage(Integer recipientUserId, Integer conversationId, String senderName) {
        send(recipientUserId,
                "NEW_MESSAGE",
                "New Message",
                "You have a new message from " + senderName + ".",
                "CONVERSATION", conversationId);
    }

    public void caseTransferred(Integer patientUserId, Integer ticketId, String caseSubject, String toDepartment) {
        send(patientUserId,
                "CASE_TRANSFERRED",
                "Case Transferred",
                "Your case \"" + caseSubject + "\" has been transferred to the " + toDepartment + " department.",
                "TICKET", ticketId);
    }
}
