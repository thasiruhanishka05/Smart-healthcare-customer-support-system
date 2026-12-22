package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.Mapper.FeedbackMapper;
import com.example.Customer_Support_System.dto.FeedbackCommentRequestDTO;
import com.example.Customer_Support_System.dto.FeedbackCommentResponseDTO;
import com.example.Customer_Support_System.dto.FeedbackRequestDTO;
import com.example.Customer_Support_System.dto.FeedbackResponseDTO;
import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class FeedbackServiceImpl implements FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final FeedbackCommentRepository feedbackCommentRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final StaffRepository staffRepository;
    private final FeedbackMapper feedbackMapper;

    public FeedbackServiceImpl(FeedbackRepository feedbackRepository,
                               FeedbackCommentRepository feedbackCommentRepository,
                               ServiceRequestRepository serviceRequestRepository,
                               TicketRepository ticketRepository,
                               UserRepository userRepository,
                               PatientRepository patientRepository,
                               StaffRepository staffRepository,
                               FeedbackMapper feedbackMapper) {
        this.feedbackRepository = feedbackRepository;
        this.feedbackCommentRepository = feedbackCommentRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.staffRepository = staffRepository;
        this.feedbackMapper = feedbackMapper;
    }

    private User resolveCurrentUser(Integer currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        return userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found with id: " + currentUserId));
    }

    private Patient resolvePatient(User user) {
        return patientRepository.findById(user.getUserId()).orElseGet(() -> {
            Patient p = new Patient();
            p.setPatientId(user.getUserId());
            p.setUser(user);
            p.setNewRecord(true);
            p.setContactName((user.getFirstName() + " " + user.getLastName()).trim());
            return patientRepository.save(p);
        });
    }

    @PersistenceContext
    private EntityManager entityManager;

    private ServiceRequest resolveOrCreateServiceRequest(Long requestId) {
        Optional<Ticket> ticketOpt = ticketRepository.findById(requestId.intValue());
        if (ticketOpt.isPresent()) {
            Ticket ticket = ticketOpt.get();
            String pName;
            if (ticket.getPatient() != null && ticket.getPatient().getUser() != null) {
                pName = (ticket.getPatient().getUser().getFirstName() + " " + ticket.getPatient().getUser().getLastName()).trim();
            } else {
                pName = "Patient #" + (ticket.getPatient() != null ? ticket.getPatient().getPatientId() : "");
            }

            String sName = (ticket.getStatus() != null && ticket.getStatus().getStatusName() != null)
                    ? ticket.getStatus().getStatusName().toUpperCase()
                    : "OPEN";
            String reqStatus;
            if (sName.contains("RESOLV")) {
                reqStatus = "RESOLVED";
            } else if (sName.contains("CLOSE")) {
                reqStatus = "CLOSED";
            } else if (sName.contains("PROGRESS")) {
                reqStatus = "IN_PROGRESS";
            } else {
                reqStatus = "OPEN";
            }

            entityManager.createNativeQuery(
                    "INSERT INTO service_requests (id, title, description, category, priority, status, department_id, patient_id, patient_name, created_at) " +
                    "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                    "ON DUPLICATE KEY UPDATE title = VALUES(title), status = VALUES(status), department_id = VALUES(department_id), patient_id = VALUES(patient_id), patient_name = VALUES(patient_name)"
            )
            .setParameter(1, requestId)
            .setParameter(2, ticket.getSubject())
            .setParameter(3, ticket.getDescription() != null ? ticket.getDescription() : "No description")
            .setParameter(4, "APPOINTMENT_ISSUE")
            .setParameter(5, "MEDIUM")
            .setParameter(6, reqStatus)
            .setParameter(7, ticket.getDepartment() != null ? ticket.getDepartment().getDepartmentId() : null)
            .setParameter(8, ticket.getPatient() != null ? ticket.getPatient().getPatientId() : null)
            .setParameter(9, pName)
            .setParameter(10, ticket.getCreatedAt() != null ? ticket.getCreatedAt() : LocalDateTime.now())
            .executeUpdate();

            entityManager.clear();

            return serviceRequestRepository.findById(requestId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service request not found"));
        }

        Optional<ServiceRequest> existing = serviceRequestRepository.findById(requestId);
        if (existing.isPresent()) {
            return existing.get();
        }

        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service request not found");
    }

    private ServiceRequest resolveRequestByIdentifier(String rawIdentifier) {
        if (rawIdentifier == null || rawIdentifier.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service request not found");
        }
        String trimmed = rawIdentifier.trim();

        // 1. Try Ticket reqRefNo exact match (case-insensitive)
        Optional<Ticket> ticketByRef = ticketRepository.findByReqRefNoIgnoreCase(trimmed);
        if (ticketByRef.isPresent()) {
            return resolveOrCreateServiceRequest(ticketByRef.get().getTicketId().longValue());
        }

        // 2. Try parsing numeric ID by removing leading REQ- or REQ prefix
        String numericOnly = trimmed.replaceAll("(?i)^REQ-?", "").trim();
        if (!numericOnly.isEmpty() && numericOnly.matches("\\d+")) {
            try {
                Long id = Long.parseLong(numericOnly);
                Optional<Ticket> ticketOpt = ticketRepository.findById(id.intValue());
                if (ticketOpt.isPresent()) {
                    return resolveOrCreateServiceRequest(id);
                }
                Optional<Ticket> refOpt1 = ticketRepository.findByReqRefNoIgnoreCase("REQ" + String.format("%03d", id));
                if (refOpt1.isPresent()) {
                    return resolveOrCreateServiceRequest(refOpt1.get().getTicketId().longValue());
                }
                Optional<Ticket> refOpt2 = ticketRepository.findByReqRefNoIgnoreCase("REQ-" + String.format("%03d", id));
                if (refOpt2.isPresent()) {
                    return resolveOrCreateServiceRequest(refOpt2.get().getTicketId().longValue());
                }
                Optional<ServiceRequest> srOpt = serviceRequestRepository.findById(id);
                if (srOpt.isPresent()) {
                    return srOpt.get();
                }
            } catch (NumberFormatException ignored) {}
        }

        // 3. Fallback: Try direct ID if numeric
        try {
            Long directId = Long.parseLong(trimmed);
            return resolveOrCreateServiceRequest(directId);
        } catch (NumberFormatException ignored) {}

        throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service request not found");
    }

    @Override
    @Transactional
    public FeedbackResponseDTO createFeedback(FeedbackRequestDTO requestDTO, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);
        if (user.getRole() != User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only patients can create feedback.");
        }

        String rawIdentifier = null;
        if (requestDTO.getRequestNumber() != null && !requestDTO.getRequestNumber().trim().isEmpty()) {
            rawIdentifier = requestDTO.getRequestNumber().trim();
        } else if (requestDTO.getServiceRequestId() != null) {
            rawIdentifier = String.valueOf(requestDTO.getServiceRequestId());
        }

        if (rawIdentifier == null || rawIdentifier.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Service request identifier is required.");
        }

        if (requestDTO.getRating() == null || requestDTO.getRating() < 1 || requestDTO.getRating() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be an integer between 1 and 5.");
        }

        if (requestDTO.getComment() != null && requestDTO.getComment().trim().length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment must not exceed 1000 characters.");
        }

        Patient patient = resolvePatient(user);
        ServiceRequest request = resolveRequestByIdentifier(rawIdentifier);

        // Ownership validation: Only the patient who owns the request can create feedback (403)
        Integer ownerPatientId = request.getPatient() != null ? request.getPatient().getPatientId() : null;
        if (ownerPatientId == null && request.getId() != null) {
            Optional<Ticket> tOpt = ticketRepository.findById(request.getId().intValue());
            if (tOpt.isPresent() && tOpt.get().getPatient() != null) {
                ownerPatientId = tOpt.get().getPatient().getPatientId();
            }
        }
        if (ownerPatientId != null && !ownerPatientId.equals(patient.getPatientId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only submit feedback for your own service requests.");
        }

        // Validate status: ONLY Resolved or Closed requests can receive feedback (400)
        if (request.getStatus() != RequestStatus.RESOLVED && request.getStatus() != RequestStatus.CLOSED) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Feedback can only be created when the request status is Resolved or Closed. Current status: " + request.getStatus());
        }

        // Reject duplicate feedback: one feedback per request
        Optional<Feedback> existing = feedbackRepository.findByServiceRequest_Id(request.getId());
        if (existing.isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Feedback has already been submitted for this service request.");
        }

        LocalDateTime now = LocalDateTime.now();
        Feedback feedback = new Feedback();
        feedback.setServiceRequest(request);
        feedback.setPatient(patient);
        feedback.setRating(requestDTO.getRating());
        feedback.setComment(requestDTO.getComment() != null ? requestDTO.getComment().trim() : null);
        feedback.setCreatedAt(now);
        feedback.setUpdatedAt(now);

        Feedback saved = feedbackRepository.save(feedback);
        return feedbackMapper.toDTO(saved);
    }

    @Override
    @Transactional
    public FeedbackResponseDTO updateFeedback(Long id, FeedbackRequestDTO requestDTO, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);
        if (user.getRole() != User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only patients can edit feedback.");
        }

        if (requestDTO.getRating() == null || requestDTO.getRating() < 1 || requestDTO.getRating() > 5) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Rating must be an integer between 1 and 5.");
        }

        if (requestDTO.getComment() != null && requestDTO.getComment().trim().length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment must not exceed 1000 characters.");
        }

        Feedback feedback = feedbackRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback not found with id: " + id));

        // Only the patient who wrote the feedback can edit it
        if (feedback.getPatient() == null || !feedback.getPatient().getPatientId().equals(user.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own feedback.");
        }

        feedback.setRating(requestDTO.getRating());
        feedback.setComment(requestDTO.getComment() != null ? requestDTO.getComment().trim() : null);
        // Ensure updatedAt differs from createdAt
        feedback.setUpdatedAt(LocalDateTime.now().plusSeconds(1));

        Feedback saved = feedbackRepository.save(feedback);
        return feedbackMapper.toDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackResponseDTO> getMyFeedback(Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);
        if (user.getRole() != User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Patient access required.");
        }

        return feedbackRepository.findByPatientId(user.getUserId()).stream()
                .map(feedbackMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public FeedbackResponseDTO getFeedbackByRequestId(Long requestId, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);

        Feedback feedback = feedbackRepository.findByServiceRequest_Id(requestId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No feedback found for service request id: " + requestId));

        // Authorization check
        if (user.getRole() == User.Role.PATIENT) {
            if (feedback.getPatient() == null || !feedback.getPatient().getPatientId().equals(user.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You can only view feedback for your own requests.");
            }
        } else if (user.getRole() != User.Role.ADMIN) {
            // Staff role: must belong to the request's department
            Staff staff = staffRepository.findById(user.getUserId()).orElse(null);
            Integer staffDeptId = (staff != null && staff.getDepartment() != null) ? staff.getDepartment().getDepartmentId() : null;
            Integer reqDeptId = (feedback.getServiceRequest() != null && feedback.getServiceRequest().getDepartment() != null)
                    ? feedback.getServiceRequest().getDepartment().getDepartmentId()
                    : null;

            if (reqDeptId != null && !reqDeptId.equals(staffDeptId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: Staff can only view feedback for their own department.");
            }
        }

        return feedbackMapper.toDTO(feedback);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackResponseDTO> getAllFeedback(Integer rating, Integer departmentId, LocalDate fromDate, LocalDate toDate, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);
        if (user.getRole() == User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: Staff or Admin role required.");
        }

        LocalDateTime startDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime endDateTime = toDate != null ? toDate.atTime(LocalTime.MAX) : null;

        List<Feedback> list;
        if (user.getRole() == User.Role.ADMIN) {
            list = feedbackRepository.findWithFilters(rating, departmentId, startDateTime, endDateTime);
        } else {
            // Staff: see feedback for requests in their own department (or assigned to them)
            Staff staff = staffRepository.findById(user.getUserId()).orElse(null);
            Integer staffDeptId = (staff != null && staff.getDepartment() != null) ? staff.getDepartment().getDepartmentId() : null;
            Integer staffUserId = user.getUserId();

            List<Feedback> candidates = feedbackRepository.findWithFilters(rating, null, startDateTime, endDateTime);

            list = candidates.stream().filter(f -> {
                ServiceRequest sr = f.getServiceRequest();
                if (sr == null) return false;

                // Check ServiceRequest department
                if (staffDeptId != null && sr.getDepartment() != null && staffDeptId.equals(sr.getDepartment().getDepartmentId())) {
                    return true;
                }

                // Check ServiceRequest assigned staff
                if (sr.getAssignedStaff() != null && sr.getAssignedStaff().getId() != null && sr.getAssignedStaff().getId().equals(staffUserId.longValue())) {
                    return true;
                }

                // Check underlying Ticket department or assigned staff
                if (sr.getId() != null) {
                    Optional<Ticket> ticketOpt = ticketRepository.findById(sr.getId().intValue());
                    if (ticketOpt.isPresent()) {
                        Ticket t = ticketOpt.get();
                        if (t.getAssignedStaff() != null && t.getAssignedStaff().getUserId() != null && t.getAssignedStaff().getUserId().equals(staffUserId)) {
                            return true;
                        }
                        if (staffDeptId != null && t.getDepartment() != null && t.getDepartment().getDepartmentId() != null && staffDeptId.equals(t.getDepartment().getDepartmentId())) {
                            return true;
                        }
                    }
                }

                return false;
            }).collect(Collectors.toList());
        }

        return list.stream()
                .map(feedbackMapper::toDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public FeedbackCommentResponseDTO addComment(Long feedbackId, FeedbackCommentRequestDTO requestDTO, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);

        // Only STAFF and ADMIN can add comments. Patients get 403.
        if (user.getRole() == User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Patients cannot add comments to feedback.");
        }

        if (requestDTO == null || requestDTO.getComment() == null || requestDTO.getComment().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment cannot be empty.");
        }

        String trimmedComment = requestDTO.getComment().trim();
        if (trimmedComment.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Comment must not exceed 1000 characters.");
        }

        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback not found with id: " + feedbackId));

        // Staff can only comment on feedback from their own department or assigned requests, otherwise 403.
        if (user.getRole() != User.Role.ADMIN) {
            Staff staff = staffRepository.findById(user.getUserId()).orElse(null);
            Integer staffDeptId = (staff != null && staff.getDepartment() != null) ? staff.getDepartment().getDepartmentId() : null;
            Integer reqDeptId = (feedback.getServiceRequest() != null && feedback.getServiceRequest().getDepartment() != null)
                    ? feedback.getServiceRequest().getDepartment().getDepartmentId()
                    : null;
            Long assignedStaffId = (feedback.getServiceRequest() != null && feedback.getServiceRequest().getAssignedStaff() != null)
                    ? feedback.getServiceRequest().getAssignedStaff().getId()
                    : null;

            boolean isDeptMatch = staffDeptId != null && reqDeptId != null && staffDeptId.equals(reqDeptId);
            boolean isAssignedMatch = assignedStaffId != null && assignedStaffId.equals(user.getUserId().longValue());

            if (!isAssignedMatch && feedback.getServiceRequest() != null && feedback.getServiceRequest().getId() != null) {
                Optional<Ticket> ticketOpt = ticketRepository.findById(feedback.getServiceRequest().getId().intValue());
                if (ticketOpt.isPresent()) {
                    Ticket t = ticketOpt.get();
                    if (t.getAssignedStaff() != null && t.getAssignedStaff().getUserId() != null && t.getAssignedStaff().getUserId().equals(user.getUserId())) {
                        isAssignedMatch = true;
                    }
                    if (t.getDepartment() != null && t.getDepartment().getDepartmentId() != null && staffDeptId != null && staffDeptId.equals(t.getDepartment().getDepartmentId())) {
                        isDeptMatch = true;
                    }
                }
            }

            if (!isDeptMatch && !isAssignedMatch) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff can only comment on feedback for requests in their department or assigned to them.");
            }
        }

        FeedbackComment comment = new FeedbackComment();
        comment.setFeedback(feedback);
        comment.setAuthor(user);
        comment.setAuthorRole(user.getRole() == User.Role.ADMIN ? "ADMIN" : "STAFF");
        comment.setComment(trimmedComment);
        comment.setCreatedAt(LocalDateTime.now());

        FeedbackComment saved = feedbackCommentRepository.save(comment);
        return feedbackMapper.toCommentDTO(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FeedbackCommentResponseDTO> getComments(Long feedbackId, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);

        Feedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback not found with id: " + feedbackId));

        // Patients can only read comments on their own feedback
        if (user.getRole() == User.Role.PATIENT) {
            if (feedback.getPatient() == null || !feedback.getPatient().getPatientId().equals(user.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Patients can only view comments on their own feedback.");
            }
        } else if (user.getRole() != User.Role.ADMIN) {
            // Staff can only view comments on feedback for their own department or assigned requests
            Staff staff = staffRepository.findById(user.getUserId()).orElse(null);
            Integer staffDeptId = (staff != null && staff.getDepartment() != null) ? staff.getDepartment().getDepartmentId() : null;
            Integer reqDeptId = (feedback.getServiceRequest() != null && feedback.getServiceRequest().getDepartment() != null)
                    ? feedback.getServiceRequest().getDepartment().getDepartmentId()
                    : null;
            Long assignedStaffId = (feedback.getServiceRequest() != null && feedback.getServiceRequest().getAssignedStaff() != null)
                    ? feedback.getServiceRequest().getAssignedStaff().getId()
                    : null;

            boolean isDeptMatch = staffDeptId != null && reqDeptId != null && staffDeptId.equals(reqDeptId);
            boolean isAssignedMatch = assignedStaffId != null && assignedStaffId.equals(user.getUserId().longValue());

            if (!isAssignedMatch && feedback.getServiceRequest() != null && feedback.getServiceRequest().getId() != null) {
                Optional<Ticket> ticketOpt = ticketRepository.findById(feedback.getServiceRequest().getId().intValue());
                if (ticketOpt.isPresent()) {
                    Ticket t = ticketOpt.get();
                    if (t.getAssignedStaff() != null && t.getAssignedStaff().getUserId() != null && t.getAssignedStaff().getUserId().equals(user.getUserId())) {
                        isAssignedMatch = true;
                    }
                    if (t.getDepartment() != null && t.getDepartment().getDepartmentId() != null && staffDeptId != null && staffDeptId.equals(t.getDepartment().getDepartmentId())) {
                        isDeptMatch = true;
                    }
                }
            }

            if (!isDeptMatch && !isAssignedMatch) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff can only view comments on feedback from their own department or assigned requests.");
            }
        }

        return feedbackCommentRepository.findByFeedback_IdOrderByCreatedAtAsc(feedbackId).stream()
                .map(feedbackMapper::toCommentDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteFeedback(Long id, Integer currentUserId) {
        User user = resolveCurrentUser(currentUserId);
        if (user.getRole() != User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only patients can delete feedback.");
        }

        Feedback feedback = feedbackRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Feedback not found with id: " + id));

        // Only the patient who wrote the feedback can delete it
        if (feedback.getPatient() == null || !feedback.getPatient().getPatientId().equals(user.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own feedback.");
        }

        // Delete associated feedback comments first to ensure no constraint violations
        List<FeedbackComment> comments = feedbackCommentRepository.findByFeedback_IdOrderByCreatedAtAsc(id);
        if (comments != null && !comments.isEmpty()) {
            feedbackCommentRepository.deleteAll(comments);
        }

        feedbackRepository.delete(feedback);
    }
}
