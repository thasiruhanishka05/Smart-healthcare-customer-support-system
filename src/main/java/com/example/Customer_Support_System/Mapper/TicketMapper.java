package com.example.Customer_Support_System.Mapper;

import com.example.Customer_Support_System.dto.TicketDTO;
import com.example.Customer_Support_System.entity.Ticket;
import org.springframework.stereotype.Component;

@Component
public class TicketMapper {

    // Entity -> DTO (for sending data OUT to the frontend)
    public TicketDTO toDTO(Ticket ticket) {
        if (ticket == null) return null;

        TicketDTO dto = new TicketDTO();
        dto.setTicketId(ticket.getTicketId());
        dto.setReqRefNo(ticket.getReqRefNo());
        dto.setSubject(ticket.getSubject());
        dto.setDescription(ticket.getDescription());

        if (ticket.getPatient() != null) {
            dto.setPatientId(ticket.getPatient().getPatientId());
            if (ticket.getPatient().getUser() != null) {
                String first = ticket.getPatient().getUser().getFirstName();
                String last = ticket.getPatient().getUser().getLastName();
                String fullName = ((first != null ? first : "") + " " + (last != null ? last : "")).trim();
                dto.setPatientName(fullName.isEmpty() ? ("Patient #" + ticket.getPatient().getPatientId()) : fullName);
            } else if (ticket.getPatient().getContactName() != null) {
                dto.setPatientName(ticket.getPatient().getContactName());
            } else {
                dto.setPatientName("Patient #" + ticket.getPatient().getPatientId());
            }
        }

        if (ticket.getCategory() != null) {
            dto.setCategoryName(ticket.getCategory().getName());
        }
        if (ticket.getPriority() != null) {
            dto.setPriorityLevel(ticket.getPriority().getLevelName());
        }
        if (ticket.getStatus() != null) {
            dto.setStatusName(ticket.getStatus().getStatusName());
        }

        if (ticket.getDepartment() != null) {
            dto.setDepartmentName(ticket.getDepartment().getName());
        }
        if (ticket.getAssignedStaff() != null) {
            dto.setAssignedStaffId(ticket.getAssignedStaff().getUserId());
            String first = ticket.getAssignedStaff().getFirstName();
            String last = ticket.getAssignedStaff().getLastName();
            String fullName = ((first != null ? first : "") + " " + (last != null ? last : "")).trim();
            dto.setAssignedStaffName(fullName.isEmpty() ? null : fullName);
        }

        dto.setIsDeleted(ticket.getIsDeleted());

        if (ticket.getUpdates() != null) {
            java.util.List<com.example.Customer_Support_System.dto.TicketUpdateDTO> updateDTOs = ticket.getUpdates().stream()
                    .map(u -> new com.example.Customer_Support_System.dto.TicketUpdateDTO(
                            u.getUpdateId(),
                            ticket.getTicketId(),
                            u.getAuthorName(),
                            u.getAuthorRole(),
                            u.getUpdateType(),
                            u.getMessage(),
                            u.getCreatedAt()
                    ))
                    .collect(java.util.stream.Collectors.toList());
            dto.setUpdates(updateDTOs);
        } else {
            dto.setUpdates(new java.util.ArrayList<>());
        }

        if (ticket.getAttachments() != null) {
            java.util.List<com.example.Customer_Support_System.dto.TicketAttachmentDTO> attachDTOs = ticket.getAttachments().stream()
                    .map(a -> new com.example.Customer_Support_System.dto.TicketAttachmentDTO(
                            a.getAttachmentId(),
                            ticket.getTicketId(),
                            a.getFileName(),
                            a.getFileType(),
                            a.getFileSize(),
                            a.getUploadedBy(),
                            a.getUploadedAt()
                    ))
                    .collect(java.util.stream.Collectors.toList());
            dto.setAttachments(attachDTOs);
        } else {
            dto.setAttachments(new java.util.ArrayList<>());
        }

        dto.setCreatedAt(ticket.getCreatedAt());
        dto.setUpdatedAt(ticket.getUpdatedAt());
        dto.setResolvedAt(ticket.getResolvedAt());
        dto.setClosedAt(ticket.getClosedAt());
        dto.setResolution(ticket.getResolution());

        return dto;
    }
}