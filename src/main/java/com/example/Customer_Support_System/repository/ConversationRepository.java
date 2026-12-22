package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Integer> {

    List<Conversation> findByPatientPatientIdOrderByUpdatedAtDesc(Integer patientId);

    List<Conversation> findByAssignedStaffUserIdOrderByUpdatedAtDesc(Integer staffUserId);

    Optional<Conversation> findFirstByPatientPatientIdAndAssignedStaffUserIdOrderByUpdatedAtDesc(Integer patientId, Integer staffUserId);

    List<Conversation> findAllByOrderByUpdatedAtDesc();

    @Query("SELECT c FROM Conversation c WHERE c.linkedTicket.ticketId = :ticketId")
    List<Conversation> findByLinkedTicketId(@Param("ticketId") Integer ticketId);

    @Query("SELECT COUNT(c) FROM Conversation c WHERE c.status = 'OPEN'")
    long countOpenConversations();

    @Query("SELECT c FROM Conversation c WHERE " +
            "LOWER(c.subject) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(c.patient.user.firstName) LIKE LOWER(CONCAT('%', :query, '%')) OR " +
            "LOWER(c.patient.user.lastName) LIKE LOWER(CONCAT('%', :query, '%'))")
    List<Conversation> searchConversations(@Param("query") String query);
}
