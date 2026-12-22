package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {

    List<Notification> findByRecipientUserIdOrderByCreatedAtDesc(Integer userId);

    List<Notification> findByRecipientUserIdAndIsReadFalseOrderByCreatedAtDesc(Integer userId);

    long countByRecipientUserIdAndIsReadFalse(Integer userId);

    @Modifying
    @Query("UPDATE Notification n SET n.isRead = true WHERE n.recipient.userId = :userId AND n.isRead = false")
    int markAllReadForUser(@Param("userId") Integer userId);
}
