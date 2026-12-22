package com.example.Customer_Support_System.Mapper;

import com.example.Customer_Support_System.dto.FeedbackCommentResponseDTO;
import com.example.Customer_Support_System.dto.FeedbackResponseDTO;
import com.example.Customer_Support_System.entity.Feedback;
import com.example.Customer_Support_System.entity.FeedbackComment;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.stream.Collectors;

@Component
public class FeedbackMapper {

    private final com.example.Customer_Support_System.repository.TicketRepository ticketRepository;

    public FeedbackMapper(com.example.Customer_Support_System.repository.TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public FeedbackResponseDTO toDTO(Feedback feedback) {
        if (feedback == null) return null;

        FeedbackResponseDTO dto = new FeedbackResponseDTO();
        dto.setId(feedback.getId());

        if (feedback.getServiceRequest() != null) {
            dto.setServiceRequestId(feedback.getServiceRequest().getId());
            dto.setRequestTitle(feedback.getServiceRequest().getTitle());
            if (feedback.getServiceRequest().getDepartment() != null) {
                dto.setDepartmentName(feedback.getServiceRequest().getDepartment().getName());
            }
            String reqRef = "REQ" + String.format("%03d", feedback.getServiceRequest().getId());
            if (ticketRepository != null) {
                java.util.Optional<com.example.Customer_Support_System.entity.Ticket> tOpt = ticketRepository.findById(feedback.getServiceRequest().getId().intValue());
                if (tOpt.isPresent() && tOpt.get().getReqRefNo() != null && !tOpt.get().getReqRefNo().trim().isEmpty()) {
                    reqRef = tOpt.get().getReqRefNo().trim();
                }
            }
            dto.setRequestNumber(reqRef);
        }

        if (feedback.getPatient() != null) {
            if (feedback.getPatient().getUser() != null) {
                String first = feedback.getPatient().getUser().getFirstName();
                String last = feedback.getPatient().getUser().getLastName();
                String fullName = ((first != null ? first : "") + " " + (last != null ? last : "")).trim();
                dto.setPatientName(fullName.isEmpty() ? ("Patient #" + feedback.getPatient().getPatientId()) : fullName);
            } else if (feedback.getPatient().getContactName() != null) {
                dto.setPatientName(feedback.getPatient().getContactName());
            } else {
                dto.setPatientName("Patient #" + feedback.getPatient().getPatientId());
            }
        }

        dto.setRating(feedback.getRating());
        dto.setComment(feedback.getComment());
        dto.setCreatedAt(feedback.getCreatedAt());
        dto.setUpdatedAt(feedback.getUpdatedAt());

        boolean isEdited = false;
        if (feedback.getCreatedAt() != null && feedback.getUpdatedAt() != null) {
            // Considered edited if updatedAt is strictly after createdAt by at least 100 milliseconds
            isEdited = ChronoUnit.MILLIS.between(feedback.getCreatedAt(), feedback.getUpdatedAt()) > 100;
        }
        dto.setEdited(isEdited);

        if (feedback.getComments() != null) {
            dto.setComments(feedback.getComments().stream()
                    .map(this::toCommentDTO)
                    .collect(Collectors.toList()));
        } else {
            dto.setComments(new ArrayList<>());
        }

        return dto;
    }

    public FeedbackCommentResponseDTO toCommentDTO(FeedbackComment comment) {
        if (comment == null) return null;

        FeedbackCommentResponseDTO dto = new FeedbackCommentResponseDTO();
        dto.setId(comment.getId());
        if (comment.getFeedback() != null) {
            dto.setFeedbackId(comment.getFeedback().getId());
        }
        if (comment.getAuthor() != null) {
            dto.setAuthorId(comment.getAuthor().getUserId());
            String first = comment.getAuthor().getFirstName();
            String last = comment.getAuthor().getLastName();
            String fullName = ((first != null ? first : "") + " " + (last != null ? last : "")).trim();
            dto.setAuthorName(fullName.isEmpty() ? ("Staff #" + comment.getAuthor().getUserId()) : fullName);
        }
        dto.setAuthorRole(comment.getAuthorRole());
        dto.setComment(comment.getComment());
        dto.setCreatedAt(comment.getCreatedAt());
        return dto;
    }
}
