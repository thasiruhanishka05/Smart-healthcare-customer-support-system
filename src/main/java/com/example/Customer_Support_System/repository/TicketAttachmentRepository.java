package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.TicketAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketAttachmentRepository extends JpaRepository<TicketAttachment, Integer> {

    List<TicketAttachment> findByTicket_TicketIdOrderByUploadedAtAsc(Integer ticketId);
}
