package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Integer> {

    List<Message> findByConversationConversationIdOrderBySentAtAsc(Integer conversationId);

    /** Returns only patient-visible messages (excludes internal staff notes). */
    @Query("SELECT m FROM Message m WHERE m.conversation.conversationId = :conversationId AND m.isInternalNote = false ORDER BY m.sentAt ASC")
    List<Message> findPublicMessagesByConversation(@Param("conversationId") Integer conversationId);

    /** Returns all messages including internal notes (staff/admin only). */
    @Query("SELECT m FROM Message m WHERE m.conversation.conversationId = :conversationId ORDER BY m.sentAt ASC")
    List<Message> findAllMessagesByConversation(@Param("conversationId") Integer conversationId);

    long countByConversationConversationId(Integer conversationId);
}
