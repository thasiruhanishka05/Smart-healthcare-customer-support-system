package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.TicketAttachmentDTO;
import com.example.Customer_Support_System.dto.TicketDTO;
import com.example.Customer_Support_System.dto.TicketUpdateDTO;

import java.util.List;

public interface TicketService {


    TicketDTO createCase(TicketDTO ticketDTO);
    TicketDTO createCase(TicketDTO ticketDTO, Integer currentUserId);

    // viewing details
    TicketDTO getTicketById(Integer ticketId);
    TicketDTO getTicketById(Integer ticketId, Integer currentUserId);

    // case history
    List<TicketDTO> getTicketsByPatient(Integer patientId);
    List<TicketDTO> getTicketsByPatient(Integer patientId, Integer currentUserId);

    // Get all tickets dashboard-----------
    List<TicketDTO> getAllTickets();
    List<TicketDTO> getAllTickets(Integer currentUserId);

    // Update case details (Patient/Staff)
    TicketDTO updateCase(Integer ticketId, TicketDTO ticketDTO, Integer currentUserId);

    // Soft-delete case (Patient/Staff)
    void deleteCase(Integer ticketId, Integer currentUserId);

    // Update category of an existing ticket
    TicketDTO categorizeCase(Integer ticketId, Integer categoryId);
    TicketDTO categorizeCase(Integer ticketId, Integer categoryId, Integer currentUserId);

    // Update priority of an existing ticket
    TicketDTO setPriority(Integer ticketId, Integer priorityId);
    TicketDTO setPriority(Integer ticketId, Integer priorityId, Integer currentUserId);

    // Update status of an existing ticket (Staff only)
    TicketDTO updateStatus(Integer ticketId, Integer statusId);
    TicketDTO updateStatus(Integer ticketId, Integer statusId, Integer currentUserId);
    TicketDTO updateStatus(Integer ticketId, Integer statusId, String statusName, Integer currentUserId);
    
    TicketDTO resolveTicket(Integer ticketId, String resolution, Integer currentUserId);

    // Assign a staff member to the ticket (Staff only)
    TicketDTO assignStaff(Integer ticketId, Integer staffId, Integer currentUserId);

    // Escalate a ticket to another staff member / higher priority
    TicketDTO escalateCase(Integer ticketId, Integer escalatedToUserId, String reason);
    TicketDTO escalateCase(Integer ticketId, Integer escalatedToUserId, String reason, Integer currentUserId);

    // Reopen a previously closed/resolved ticket
    TicketDTO reopenCase(Integer ticketId);
    TicketDTO reopenCase(Integer ticketId, Integer currentUserId);

    // Add note / update to ticket
    TicketUpdateDTO addNote(Integer ticketId, String message, boolean isInternal, Integer currentUserId);

    // Add attachment to ticket
    TicketAttachmentDTO addAttachment(Integer ticketId, String fileName, String fileType, Long fileSize, String uploadedBy, Integer currentUserId);

    // Download attachment
    org.springframework.core.io.Resource downloadAttachment(Integer ticketId, Integer attachmentId, Integer currentUserId);
    com.example.Customer_Support_System.entity.TicketAttachment getAttachmentMetadata(Integer ticketId, Integer attachmentId, Integer currentUserId);
}