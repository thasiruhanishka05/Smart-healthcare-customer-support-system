package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.Mapper.TicketMapper;
import com.example.Customer_Support_System.dto.TicketAttachmentDTO;
import com.example.Customer_Support_System.dto.TicketDTO;
import com.example.Customer_Support_System.dto.TicketUpdateDTO;
import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service // Singleton Pattern
@Transactional
public class TicketServiceImpl implements TicketService {

    private final TicketRepository ticketRepository;
    private final TicketCategoryRepository categoryRepository;
    private final TicketPriorityRepository priorityRepository;
    private final TicketStatusRepository statusRepository;
    private final DepartmentRepository departmentRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final TicketUpdateRepository updateRepository;
    private final TicketAttachmentRepository attachmentRepository;
    private final StaffRepository staffRepository;
    private final TicketMapper ticketMapper;
    private final NotificationService notificationService;
    private final ConversationRepository conversationRepository;
    private final AppointmentRepository appointmentRepository;
    private final FeedbackRepository feedbackRepository;
    private final FeedbackCommentRepository feedbackCommentRepository;
    private final ServiceRequestRepository serviceRequestRepository;
    private final PatientReportRepository patientReportRepository;

    public TicketServiceImpl(TicketRepository ticketRepository,
                             TicketCategoryRepository categoryRepository,
                             TicketPriorityRepository priorityRepository,
                             TicketStatusRepository statusRepository,
                             DepartmentRepository departmentRepository,
                             PatientRepository patientRepository,
                             UserRepository userRepository,
                             TicketUpdateRepository updateRepository,
                             TicketAttachmentRepository attachmentRepository,
                             StaffRepository staffRepository,
                             TicketMapper ticketMapper,
                             NotificationService notificationService,
                             ConversationRepository conversationRepository,
                             AppointmentRepository appointmentRepository,
                             FeedbackRepository feedbackRepository,
                             FeedbackCommentRepository feedbackCommentRepository,
                             ServiceRequestRepository serviceRequestRepository,
                             PatientReportRepository patientReportRepository) {
        this.ticketRepository = ticketRepository;
        this.categoryRepository = categoryRepository;
        this.priorityRepository = priorityRepository;
        this.statusRepository = statusRepository;
        this.departmentRepository = departmentRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.updateRepository = updateRepository;
        this.attachmentRepository = attachmentRepository;
        this.staffRepository = staffRepository;
        this.ticketMapper = ticketMapper;
        this.notificationService = notificationService;
        this.conversationRepository = conversationRepository;
        this.appointmentRepository = appointmentRepository;
        this.feedbackRepository = feedbackRepository;
        this.feedbackCommentRepository = feedbackCommentRepository;
        this.serviceRequestRepository = serviceRequestRepository;
        this.patientReportRepository = patientReportRepository;
    }


    // CREATE REQUEST

    @Override
    public TicketDTO createCase(TicketDTO ticketDTO) {
        return createCase(ticketDTO, null);
    }

    @Override
    public TicketDTO createCase(TicketDTO ticketDTO, Integer currentUserId) {
        if (ticketDTO == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ticket payload cannot be null");
        }
        if (ticketDTO.getSubject() == null || ticketDTO.getSubject().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subject is required");
        }
        if (ticketDTO.getCategoryName() == null || ticketDTO.getCategoryName().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category is required");
        }
        if (ticketDTO.getDescription() == null || ticketDTO.getDescription().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description is required");
        }
        if (ticketDTO.getPriorityLevel() == null || ticketDTO.getPriorityLevel().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Priority is required");
        }
        if (ticketDTO.getPatientId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient ID is required");
        }

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null) {
            if (isStaff(currentUser)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: Staff members cannot create service requests. Service requests must be submitted by patients.");
            }
            if (isPatient(currentUser)) {
                // Patient ID must belong to the currently logged-in patient
                if (!currentUser.getUserId().equals(ticketDTO.getPatientId())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: Patient cannot create request for another patient's ID.");
                }
            }
        }

        Ticket ticket = new Ticket();
        ticket.setSubject(ticketDTO.getSubject().trim());
        ticket.setDescription(ticketDTO.getDescription().trim());

        // 1. Resolve Patient
        Patient patient = resolveOrCreatePatient(ticketDTO.getPatientId());
        ticket.setPatient(patient);

        // 2. Resolve Category
        TicketCategory category = categoryRepository.findByNameIgnoreCase(ticketDTO.getCategoryName().trim())
                .orElseGet(() -> categoryRepository.findAll().stream().findFirst().orElseGet(() ->
                        categoryRepository.save(new TicketCategory(null, ticketDTO.getCategoryName().trim(), "Category description"))
                ));
        ticket.setCategory(category);

        // 3. Resolve Priority
        TicketPriority priority = priorityRepository.findByLevelNameIgnoreCase(ticketDTO.getPriorityLevel().trim())
                .orElseGet(() -> priorityRepository.findByLevelNameIgnoreCase("MEDIUM").orElseGet(() ->
                        priorityRepository.findAll().stream().findFirst().orElseGet(() ->
                                priorityRepository.save(new TicketPriority(null, "MEDIUM", 24))
                        )
                ));
        ticket.setPriority(priority);

        // 4. Initial status MUST be "Submitted"
        TicketStatus status = statusRepository.findByStatusNameIgnoreCase("Submitted")
                .orElseGet(() -> statusRepository.save(new TicketStatus(null, "Submitted")));
        ticket.setStatus(status);

        // 5. Resolve Department (Optional)
        if (ticketDTO.getDepartmentName() != null && !ticketDTO.getDepartmentName().trim().isEmpty()) {
            departmentRepository.findByNameIgnoreCase(ticketDTO.getDepartmentName().trim())
                    .ifPresent(ticket::setDepartment);
        }

        LocalDateTime now = LocalDateTime.now();
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);

        Ticket saved = ticketRepository.save(ticket);
        saved.setReqRefNo(String.format("REQ%03d", saved.getTicketId()));
        saved = ticketRepository.save(saved);

        // Record initial submission in audit log
        String creatorName = (patient.getUser() != null)
                ? (patient.getUser().getFirstName() + " " + patient.getUser().getLastName()).trim()
                : (patient.getContactName() != null ? patient.getContactName() : "Patient #" + patient.getPatientId());

        recordUpdate(saved, currentUser, creatorName, "PATIENT", "STATUS_CHANGE",
                "Service request submitted with initial status 'Submitted'.");

        if (patient.getUser() != null) {
            try {
                notificationService.send(
                        patient.getUser().getUserId(),
                        "TICKET_CREATED",
                        "Support Ticket Created",
                        "Your request '" + saved.getSubject() + "' has been received and ticket ID " + saved.getReqRefNo() + " was created.",
                        "TICKET",
                        saved.getTicketId()
                );
            } catch (Exception ex) {
                System.err.println("Warning: Failed to send TICKET_CREATED notification for ticket "
                        + saved.getTicketId() + ": " + ex.getMessage());
            }
        }

        return ticketMapper.toDTO(saved);
    }


    // GET TICKET BY ID


    @Override
    @Transactional(readOnly = true)
    public TicketDTO getTicketById(Integer ticketId) {
        return getTicketById(ticketId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public TicketDTO getTicketById(Integer ticketId, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            // Patient can only view their own requests
            if (ticket.getPatient() == null || !ticket.getPatient().getPatientId().equals(currentUser.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot view another patient's request.");
            }
        }

        return ticketMapper.toDTO(ticket);
    }


    // GET TICKETS BY PATIENT
    @Override
    @Transactional(readOnly = true)
    public List<TicketDTO> getTicketsByPatient(Integer patientId) {
        return getTicketsByPatient(patientId, null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketDTO> getTicketsByPatient(Integer patientId, Integer currentUserId) {
        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            if (!currentUser.getUserId().equals(patientId)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot view another patient's requests.");
            }
        }

        return ticketRepository.findByPatient_PatientId(patientId).stream()
                .map(ticketMapper::toDTO)
                .collect(Collectors.toList());
    }


    // GET ALL TICKETS
    @Override
    @Transactional(readOnly = true)
    public List<TicketDTO> getAllTickets() {
        return getAllTickets(null);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TicketDTO> getAllTickets(Integer currentUserId) {
        User currentUser = resolveCurrentUser(currentUserId);
        
        if (currentUser != null) {
            if (isPatient(currentUser)) {
                // A patient calling getAllTickets only sees their own requests
                return ticketRepository.findByPatient_PatientId(currentUser.getUserId()).stream()
                        .map(ticketMapper::toDTO)
                        .collect(Collectors.toList());
            } else if (isStaff(currentUser)) {
                // Staff see requests assigned to them OR their department
                Integer staffId = currentUser.getUserId();
                Staff staffInfo = staffRepository.findById(staffId).orElse(null);
                Integer deptId = (staffInfo != null && staffInfo.getDepartment() != null) ? staffInfo.getDepartment().getDepartmentId() : null;
                
                return ticketRepository.findAll(Sort.by(Sort.Direction.DESC, "ticketId")).stream()
                        .filter(t -> deptId == null ||
                                     (t.getAssignedStaff() != null && t.getAssignedStaff().getUserId().equals(staffId)) ||
                                     (t.getDepartment() != null && t.getDepartment().getDepartmentId().equals(deptId)))
                        .map(ticketMapper::toDTO)
                        .collect(Collectors.toList());
            }
        }

        // Admin sees all
        return ticketRepository.findAll(Sort.by(Sort.Direction.DESC, "ticketId")).stream()
                .map(ticketMapper::toDTO)
                .collect(Collectors.toList());
    }


    // UPDATE CASE (Patient / Staff)
    @Override
    public TicketDTO updateCase(Integer ticketId, TicketDTO ticketDTO, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required to edit a service request.");
        }
        if (isStaff(currentUser)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Staff members cannot edit service request details.");
        }
        if (isPatient(currentUser)) {
            // Patient ownership check
            if (ticket.getPatient() == null || !ticket.getPatient().getPatientId().equals(currentUser.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot edit another patient's request.");
            }

            // Prevent editing if resolved or closed
            String currentStatus = ticket.getStatus() != null ? ticket.getStatus().getStatusName().toLowerCase() : "";
            if (currentStatus.contains("resolv") || currentStatus.contains("closed")) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot update a request that has already been resolved or closed.");
            }
        }

        // Validate inputs (Task 1)
        if (ticketDTO.getSubject() != null && ticketDTO.getSubject().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Title/Subject cannot be empty.");
        }
        if (ticketDTO.getDescription() != null && ticketDTO.getDescription().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Description cannot be empty.");
        }

        if (ticketDTO.getSubject() != null && !ticketDTO.getSubject().trim().isEmpty()) {
            ticket.setSubject(ticketDTO.getSubject().trim());
        }
        if (ticketDTO.getDescription() != null && !ticketDTO.getDescription().trim().isEmpty()) {
            ticket.setDescription(ticketDTO.getDescription().trim());
        }
        if (ticketDTO.getCategoryName() != null && !ticketDTO.getCategoryName().trim().isEmpty()) {
            categoryRepository.findByNameIgnoreCase(ticketDTO.getCategoryName().trim())
                    .ifPresent(ticket::setCategory);
        }
        if (ticketDTO.getPriorityLevel() != null && !ticketDTO.getPriorityLevel().trim().isEmpty()) {
            priorityRepository.findByLevelNameIgnoreCase(ticketDTO.getPriorityLevel().trim())
                    .ifPresent(ticket::setPriority);
        }
        if (ticketDTO.getDepartmentName() != null && !ticketDTO.getDepartmentName().trim().isEmpty()) {
            departmentRepository.findByNameIgnoreCase(ticketDTO.getDepartmentName().trim())
                    .ifPresent(ticket::setDepartment);
        }

        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);

        String authorName = (currentUser != null) ? (currentUser.getFirstName() + " " + currentUser.getLastName()).trim() : "User";
        String authorRole = (currentUser != null) ? currentUser.getRole().name() : "PATIENT";
        recordUpdate(saved, currentUser, authorName, authorRole, "NOTE", "Request details updated.");

        return ticketMapper.toDTO(saved);
    }


    // DELETE CASE (Hard-delete)
    @Override
    public void deleteCase(Integer ticketId, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null) {
            if (isStaff(currentUser)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: Staff members cannot delete service requests. Only patients can delete their own requests.");
            }
            if (isPatient(currentUser)) {
                // Patient ownership check
                if (ticket.getPatient() == null || !ticket.getPatient().getPatientId().equals(currentUser.getUserId())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operation denied: You cannot delete another patient's request.");
                }

                // Cannot delete resolved/closed request
                String currentStatus = ticket.getStatus() != null ? ticket.getStatus().getStatusName().toLowerCase() : "";
                if (currentStatus.contains("resolv") || currentStatus.contains("closed")) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cannot delete a request that has already been resolved or closed.");
                }
            }
        }

        // 1. Delete physical files from disk for all attachments safely
        if (ticket.getAttachments() != null) {
            java.nio.file.Path baseDir = java.nio.file.Paths.get("uploads/attachments").toAbsolutePath().normalize();
            for (TicketAttachment att : ticket.getAttachments()) {
                if (att.getFileName() != null) {
                    String sanitized = att.getFileName().replaceAll("[^a-zA-Z0-9._-]", "_");
                    java.nio.file.Path specificPath = baseDir.resolve("TKT_" + ticketId + "_" + att.getAttachmentId() + "_" + sanitized).normalize();
                    java.nio.file.Path directPath = baseDir.resolve(sanitized).normalize();
                    try {
                        if (specificPath.startsWith(baseDir)) {
                            java.nio.file.Files.deleteIfExists(specificPath);
                        }
                        if (directPath.startsWith(baseDir)) {
                            java.nio.file.Files.deleteIfExists(directPath);
                        }
                    } catch (Exception ignored) {}
                }
            }
        }

        // 2. Unlink any conversation linking to this ticket
        List<Conversation> linkedConversations = conversationRepository.findByLinkedTicketId(ticketId);
        if (linkedConversations != null) {
            for (Conversation conv : linkedConversations) {
                conv.setLinkedTicket(null);
                conversationRepository.save(conv);
            }
        }

        // 3. Unlink any appointment linking to this ticket
        List<Appointment> linkedAppointments = appointmentRepository.findByLinkedTicket_TicketId(ticketId);
        if (linkedAppointments != null) {
            for (Appointment appt : linkedAppointments) {
                appt.setLinkedTicket(null);
                appointmentRepository.save(appt);
            }
        }

        // 4. Handle Feedback & FeedbackComments and mirrored ServiceRequest
        Long reqId = ticketId.longValue();
        Optional<Feedback> feedbackOpt = feedbackRepository.findByServiceRequest_Id(reqId);
        if (feedbackOpt.isPresent()) {
            Feedback fb = feedbackOpt.get();
            List<FeedbackComment> comments = feedbackCommentRepository.findByFeedback_IdOrderByCreatedAtAsc(fb.getId());
            if (comments != null && !comments.isEmpty()) {
                feedbackCommentRepository.deleteAll(comments);
            }
            feedbackRepository.delete(fb);
        }

        // 5. Unlink patient reports pointing to mirrored service request if any
        List<PatientReport> reports = patientReportRepository.findByServiceRequest_Id(reqId);
        if (reports != null) {
            for (PatientReport r : reports) {
                r.setServiceRequest(null);
                patientReportRepository.save(r);
            }
        }

        // 6. Delete mirrored ServiceRequest row if present
        if (serviceRequestRepository.existsById(reqId)) {
            serviceRequestRepository.deleteById(reqId);
        }

        // 7. Hard-delete the ticket itself (JPA cascades updates, attachments, internal notes, satisfaction feedback)
        ticketRepository.delete(ticket);
        ticketRepository.flush();
    }


    // CATEGORIZE & PRIORITY
    @Override
    public TicketDTO categorizeCase(Integer ticketId, Integer categoryId) {
        return categorizeCase(ticketId, categoryId, null);
    }

    @Override
    public TicketDTO categorizeCase(Integer ticketId, Integer categoryId, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));
        TicketCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found with id: " + categoryId));

        ticket.setCategory(category);
        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);

        User currentUser = resolveCurrentUser(currentUserId);
        recordUpdate(saved, currentUser, getAuthorName(currentUser), getAuthorRole(currentUser), "NOTE",
                "Category updated to '" + category.getName() + "'.");

        return ticketMapper.toDTO(saved);
    }

    @Override
    public TicketDTO setPriority(Integer ticketId, Integer priorityId) {
        return setPriority(ticketId, priorityId, null);
    }

    @Override
    public TicketDTO setPriority(Integer ticketId, Integer priorityId, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));
        TicketPriority priority = priorityRepository.findById(priorityId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Priority not found with id: " + priorityId));

        ticket.setPriority(priority);
        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);

        User currentUser = resolveCurrentUser(currentUserId);
        recordUpdate(saved, currentUser, getAuthorName(currentUser), getAuthorRole(currentUser), "NOTE",
                "Priority updated to '" + priority.getLevelName() + "'.");

        return ticketMapper.toDTO(saved);
    }


    // UPDATE STATUS (Staff Only)
    // Workflow: Submitted -> Assigned -> In Progress -> Resolved

    @Override
    public TicketDTO updateStatus(Integer ticketId, Integer statusId) {
        return updateStatus(ticketId, statusId, null, null);
    }

    @Override
    public TicketDTO updateStatus(Integer ticketId, Integer statusId, Integer currentUserId) {
        return updateStatus(ticketId, statusId, null, currentUserId);
    }

    @Override
    public TicketDTO updateStatus(Integer ticketId, Integer statusId, String statusName, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        TicketStatus newStatus = null;
        if (statusName != null && !statusName.trim().isEmpty()) {
            newStatus = statusRepository.findByStatusNameIgnoreCase(statusName.trim()).orElse(null);
        }
        if (newStatus == null && statusId != null) {
            newStatus = statusRepository.findById(statusId).orElse(null);
            if (newStatus == null) {
                String fallbackName = switch (statusId) {
                    case 1 -> "Submitted";
                    case 2 -> "Assigned";
                    case 3 -> "In Progress";
                    case 4 -> "Resolved";
                    case 5 -> "Open";
                    case 6 -> "Under Review";
                    case 7 -> "Closed";
                    default -> null;
                };
                if (fallbackName != null) {
                    newStatus = statusRepository.findByStatusNameIgnoreCase(fallbackName).orElse(null);
                }
            }
        }

        if (newStatus == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Status not found with provided id: " + statusId + (statusName != null ? " or name: " + statusName : ""));
        }

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            // ONLY STAFF MEMBERS can change the request workflow status
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operation denied: Only staff members can change the request workflow status.");
        }

        String oldStatusName = ticket.getStatus() != null ? ticket.getStatus().getStatusName() : "Unknown";
        String newStatusName = newStatus.getStatusName();

        // Staff resolution rule: request should be handled/completed
        if (newStatusName.equalsIgnoreCase("RESOLVED")) {
            if (ticket.getAssignedStaff() == null && currentUser != null && isStaff(currentUser)) {
                ticket.setAssignedStaff(currentUser);
            }
            ticket.setResolvedAt(LocalDateTime.now());
        } else if (newStatusName.equalsIgnoreCase("CLOSED")) {
            if (ticket.getResolvedAt() == null) {
                ticket.setResolvedAt(LocalDateTime.now());
            }
            ticket.setClosedAt(LocalDateTime.now());
        } else if (newStatusName.equalsIgnoreCase("REOPENED")) {
            ticket.setResolvedAt(null);
            ticket.setClosedAt(null);
            ticket.setResolution(null);
        } else if (newStatusName.equalsIgnoreCase("ESCALATED")) {
            // Ensure priority bump maybe, or just track escalation
        } else {
            ticket.setResolvedAt(null);
            ticket.setClosedAt(null);
        }

        ticket.setStatus(newStatus);
        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);

        String staffName = (currentUser != null) ? (currentUser.getFirstName() + " " + currentUser.getLastName()).trim() : "Support Officer";
        recordUpdate(saved, currentUser, staffName, "STAFF", "STATUS_CHANGE",
                "Status changed from '" + oldStatusName + "' to '" + newStatusName + "' by " + staffName + ".");

        if (saved.getPatient() != null && saved.getPatient().getUser() != null) {
            notificationService.caseStatusChanged(
                    saved.getPatient().getUser().getUserId(),
                    saved.getTicketId(),
                    saved.getSubject(),
                    newStatusName
            );
        }

        return ticketMapper.toDTO(saved);
    }


    @Override
    public TicketDTO resolveTicket(Integer ticketId, String resolution, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operation denied: Only staff can resolve tickets.");
        }

        TicketStatus resolvedStatus = statusRepository.findByStatusNameIgnoreCase("RESOLVED")
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "RESOLVED status missing in DB."));

        ticket.setStatus(resolvedStatus);
        ticket.setResolution(resolution);
        ticket.setResolvedAt(LocalDateTime.now());
        ticket.setUpdatedAt(LocalDateTime.now());
        
        if (ticket.getAssignedStaff() == null && currentUser != null && isStaff(currentUser)) {
            ticket.setAssignedStaff(currentUser);
        }

        Ticket saved = ticketRepository.save(ticket);

        String staffName = (currentUser != null) ? (currentUser.getFirstName() + " " + currentUser.getLastName()).trim() : "Support Officer";
        recordUpdate(saved, currentUser, staffName, "STAFF", "RESOLUTION", "Case resolved: " + resolution);

        if (saved.getPatient() != null && saved.getPatient().getUser() != null) {
            notificationService.send(
                    saved.getPatient().getUser().getUserId(),
                    "CASE_RESOLVED",
                    "Case Resolved",
                    "Your case '" + saved.getSubject() + "' has been resolved. Resolution: " + resolution,
                    "TICKET",
                    saved.getTicketId()
            );
        }

        return ticketMapper.toDTO(saved);
    }

    // ASSIGN STAFF (Staff Only)
    @Override
    public TicketDTO assignStaff(Integer ticketId, Integer staffId, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operation denied: Patients cannot assign staff.");
        }

        User staff = userRepository.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff user not found with id: " + staffId));

        ticket.setAssignedStaff(staff);

        // When a staff member takes/assigns the request: Status can become "Assigned"
        if (ticket.getStatus() != null &&
                (ticket.getStatus().getStatusName().equalsIgnoreCase("Submitted") ||
                 ticket.getStatus().getStatusName().equalsIgnoreCase("Open"))) {
            statusRepository.findByStatusNameIgnoreCase("Assigned").ifPresent(ticket::setStatus);
        }

        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);

        String assignedTo = staff.getFirstName() + " " + staff.getLastName();
        recordUpdate(saved, currentUser, getAuthorName(currentUser), "STAFF", "ASSIGNMENT",
                "Request assigned to " + assignedTo + ".");

        if (saved.getPatient() != null && saved.getPatient().getUser() != null) {
            notificationService.caseAssigned(
                    saved.getPatient().getUser().getUserId(),
                    saved.getTicketId(),
                    saved.getSubject(),
                    assignedTo
            );
        }

        return ticketMapper.toDTO(saved);
    }


    // ESCALATE CASE
    @Override
    public TicketDTO escalateCase(Integer ticketId, Integer escalatedToUserId, String reason) {
        return escalateCase(ticketId, escalatedToUserId, reason, null);
    }

    @Override
    public TicketDTO escalateCase(Integer ticketId, Integer escalatedToUserId, String reason, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));
        User staff = userRepository.findById(escalatedToUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff user not found with id: " + escalatedToUserId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Operation denied: Patients cannot escalate requests.");
        }

        ticket.setAssignedStaff(staff);

        // Boost priority to Urgent or High
        priorityRepository.findByLevelNameIgnoreCase("Urgent")
                .or(() -> priorityRepository.findByLevelNameIgnoreCase("High"))
                .ifPresent(ticket::setPriority);

        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);

        String noteMsg = "Request escalated to " + staff.getFirstName() + " " + staff.getLastName() +
                (reason != null && !reason.trim().isEmpty() ? ". Reason: " + reason.trim() : ".");
        recordUpdate(saved, currentUser, getAuthorName(currentUser), "STAFF", "ASSIGNMENT", noteMsg);

        if (saved.getPatient() != null && saved.getPatient().getUser() != null) {
            notificationService.send(
                    saved.getPatient().getUser().getUserId(),
                    "CASE_ESCALATED",
                    "Case Escalated",
                    "Your case '" + saved.getSubject() + "' has been escalated for further review.",
                    "TICKET",
                    saved.getTicketId()
            );
        }

        return ticketMapper.toDTO(saved);
    }


    // REOPEN CASE
    @Override
    public TicketDTO reopenCase(Integer ticketId) {
        return reopenCase(ticketId, null);
    }

    @Override
    public TicketDTO reopenCase(Integer ticketId, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            // Patient must own the ticket to reopen it
            if (ticket.getPatient() == null || !ticket.getPatient().getPatientId().equals(currentUser.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot reopen another patient's request.");
            }
        }

        // When reopened, status should return to an appropriate active status such as "In Progress" or "Assigned"
        TicketStatus activeStatus = statusRepository.findByStatusNameIgnoreCase("In Progress")
                .or(() -> statusRepository.findByStatusNameIgnoreCase("Assigned"))
                .or(() -> statusRepository.findByStatusNameIgnoreCase("Open"))
                .orElseGet(() -> statusRepository.findAll().stream().findFirst().orElse(null));

        if (activeStatus != null) {
            ticket.setStatus(activeStatus);
        }
        ticket.setResolvedAt(null);
        ticket.setUpdatedAt(LocalDateTime.now());
        Ticket saved = ticketRepository.save(ticket);

        String reopenerName = getAuthorName(currentUser);
        String reopenerRole = getAuthorRole(currentUser);
        recordUpdate(saved, currentUser, reopenerName, reopenerRole, "REOPEN",
                "Request reopened with status '" + (activeStatus != null ? activeStatus.getStatusName() : "In Progress") + "'.");

        if (saved.getPatient() != null && saved.getPatient().getUser() != null) {
            notificationService.send(
                    saved.getPatient().getUser().getUserId(),
                    "CASE_REOPENED",
                    "Case Reopened",
                    "Your case '" + saved.getSubject() + "' has been reopened.",
                    "TICKET",
                    saved.getTicketId()
            );
        }

        return ticketMapper.toDTO(saved);
    }


    // ADD NOTE / UPDATE
    @Override
    public TicketUpdateDTO addNote(Integer ticketId, String message, boolean isInternal, Integer currentUserId) {
        if (message == null || message.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message content cannot be empty.");
        }

        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            if (ticket.getPatient() == null || !ticket.getPatient().getPatientId().equals(currentUser.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot add notes to another patient's request.");
            }
            // Patients cannot post internal staff notes
            isInternal = false;
        }

        String authorName = getAuthorName(currentUser);
        String authorRole = getAuthorRole(currentUser);
        String type = isInternal ? "INTERNAL_NOTE" : "NOTE";

        TicketUpdate update = recordUpdate(ticket, currentUser, authorName, authorRole, type, message.trim());
        ticket.setUpdatedAt(LocalDateTime.now());
        ticketRepository.save(ticket);

        return new TicketUpdateDTO(
                update.getUpdateId(),
                ticket.getTicketId(),
                update.getAuthorName(),
                update.getAuthorRole(),
                update.getUpdateType(),
                update.getMessage(),
                update.getCreatedAt()
        );
    }

    // ==========================================
    // ADD ATTACHMENT
    // ==========================================

    @Override
    public TicketAttachmentDTO addAttachment(Integer ticketId, String fileName, String fileType, Long fileSize, String uploadedBy, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser != null && isPatient(currentUser)) {
            if (ticket.getPatient() == null || !ticket.getPatient().getPatientId().equals(currentUser.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot add attachments to another patient's request.");
            }
        }

        TicketAttachment attachment = new TicketAttachment();
        attachment.setTicket(ticket);
        attachment.setFileName(fileName != null ? fileName : "attachment");
        attachment.setFileType(fileType != null ? fileType : "application/octet-stream");
        attachment.setFileSize(fileSize != null ? fileSize : 0L);
        attachment.setUploadedBy(uploadedBy != null ? uploadedBy : getAuthorName(currentUser));
        attachment.setUploadedAt(LocalDateTime.now());

        TicketAttachment saved = attachmentRepository.save(attachment);
        ticket.setUpdatedAt(LocalDateTime.now());
        ticketRepository.save(ticket);

        return new TicketAttachmentDTO(
                saved.getAttachmentId(),
                ticket.getTicketId(),
                saved.getFileName(),
                saved.getFileType(),
                saved.getFileSize(),
                saved.getUploadedBy(),
                saved.getUploadedAt()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public TicketAttachment getAttachmentMetadata(Integer ticketId, Integer attachmentId, Integer currentUserId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket not found with id: " + ticketId));

        TicketAttachment attachment = attachmentRepository.findById(attachmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Attachment not found with id: " + attachmentId));

        if (attachment.getTicket() == null || !attachment.getTicket().getTicketId().equals(ticketId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Attachment does not belong to ticket #" + ticketId);
        }

        User currentUser = resolveCurrentUser(currentUserId);
        if (currentUser == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required to download attachments.");
        }

        // Authorization check
        if (currentUser.getRole() == User.Role.ADMIN) {
            // Admin permitted
        } else if (isPatient(currentUser)) {
            if (ticket.getPatient() == null || !ticket.getPatient().getPatientId().equals(currentUser.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot download attachments for another patient's request.");
            }
        } else if (isStaff(currentUser)) {
            Staff staff = staffRepository.findById(currentUser.getUserId()).orElse(null);
            Integer staffDeptId = (staff != null && staff.getDepartment() != null) ? staff.getDepartment().getDepartmentId() : null;
            Integer ticketDeptId = (ticket.getDepartment() != null) ? ticket.getDepartment().getDepartmentId() : null;

            boolean isAssigned = ticket.getAssignedStaff() != null && ticket.getAssignedStaff().getUserId().equals(currentUser.getUserId());
            boolean isDeptStaff = (ticketDeptId == null) || (staffDeptId != null && staffDeptId.equals(ticketDeptId));

            if (!isAssigned && !isDeptStaff) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You are not authorized to download attachments for this department request.");
            }
        } else {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied.");
        }

        return attachment;
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.core.io.Resource downloadAttachment(Integer ticketId, Integer attachmentId, Integer currentUserId) {
        TicketAttachment attachment = getAttachmentMetadata(ticketId, attachmentId, currentUserId);

        try {
            java.nio.file.Path baseDir = java.nio.file.Paths.get("uploads/attachments").toAbsolutePath().normalize();
            if (!java.nio.file.Files.exists(baseDir)) {
                java.nio.file.Files.createDirectories(baseDir);
            }

            String sanitized = attachment.getFileName().replaceAll("[^a-zA-Z0-9._-]", "_");
            java.nio.file.Path specificPath = baseDir.resolve("TKT_" + ticketId + "_" + attachmentId + "_" + sanitized).normalize();
            java.nio.file.Path directPath = baseDir.resolve(sanitized).normalize();

            // Prevent path traversal
            if (!specificPath.startsWith(baseDir) || !directPath.startsWith(baseDir)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path traversal attempt.");
            }

            if (java.nio.file.Files.exists(specificPath) && java.nio.file.Files.isRegularFile(specificPath)) {
                return new org.springframework.core.io.UrlResource(specificPath.toUri());
            } else if (java.nio.file.Files.exists(directPath) && java.nio.file.Files.isRegularFile(directPath)) {
                return new org.springframework.core.io.UrlResource(directPath.toUri());
            } else {
                // If physical file does not exist on disk, serve fallback content with attachment metadata
                byte[] content = ("Attachment File: " + attachment.getFileName() +
                        "\nUploaded By: " + attachment.getUploadedBy() +
                        "\nDate: " + attachment.getUploadedAt() +
                        "\nTicket: #" + ticketId).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                return new org.springframework.core.io.ByteArrayResource(content);
            }
        } catch (java.io.IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error reading attachment file: " + e.getMessage());
        }
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private User resolveCurrentUser(Integer currentUserId) {
        if (currentUserId == null) return null;
        return userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found with id: " + currentUserId));
    }

    private boolean isPatient(User user) {
        return user != null && user.getRole() == User.Role.PATIENT;
    }

    private boolean isStaff(User user) {
        return user != null && user.getRole() != User.Role.PATIENT;
    }

    private String getAuthorName(User user) {
        if (user == null) return "System";
        String fullName = ((user.getFirstName() != null ? user.getFirstName() : "") + " " +
                (user.getLastName() != null ? user.getLastName() : "")).trim();
        return fullName.isEmpty() ? "User #" + user.getUserId() : fullName;
    }

    private String getAuthorRole(User user) {
        if (user == null) return "SYSTEM";
        return user.getRole() == User.Role.PATIENT ? "PATIENT" : "STAFF";
    }

    private TicketUpdate recordUpdate(Ticket ticket, User user, String authorName, String authorRole, String updateType, String message) {
        TicketUpdate update = new TicketUpdate();
        update.setTicket(ticket);
        update.setUser(user);
        update.setAuthorName(authorName);
        update.setAuthorRole(authorRole);
        update.setUpdateType(updateType);
        update.setMessage(message);
        update.setCreatedAt(LocalDateTime.now());
        TicketUpdate saved = updateRepository.save(update);
        if (ticket.getUpdates() != null) {
            ticket.getUpdates().add(saved);
        }
        return saved;
    }

    private Patient resolveOrCreatePatient(Integer patientId) {
        if (patientId != null) {
            Patient existing = patientRepository.findById(patientId).orElse(null);
            if (existing != null) {
                return existing;
            }
            User existingUser = userRepository.findById(patientId).orElse(null);
            if (existingUser != null) {
                Patient p = new Patient();
                p.setPatientId(existingUser.getUserId());
                p.setUser(existingUser);
                p.setNewRecord(true);
                p.setDateOfBirth(LocalDate.of(1990, 1, 1));
                p.setGender("Other");
                p.setBloodGroup("O+");
                p.setMedicalRefNo("MRN-" + existingUser.getUserId());
                return patientRepository.save(p);
            }
        }

        List<Patient> allPatients = patientRepository.findAll();
        if (!allPatients.isEmpty()) {
            return allPatients.get(0);
        }

        User user = new User();
        user.setFirstName("Sarah");
        user.setLastName("Jenkins");
        user.setEmail("sarah.jenkins@smarthealth.com");
        user.setPasswordHash("$2a$10$defaultDummyHashForDevModeOnly123456");
        user.setPhone("+1-555-0144");
        user.setRole(User.Role.PATIENT);
        user.setStatus(User.Status.ACTIVE);
        user.setCreatedAt(LocalDateTime.now());
        User savedUser = userRepository.save(user);

        Patient patient = new Patient();
        patient.setPatientId(savedUser.getUserId());
        patient.setUser(savedUser);
        patient.setNewRecord(true);
        patient.setDateOfBirth(LocalDate.of(1989, 4, 12));
        patient.setGender("Female");
        patient.setStreet("452 Lexington Ave");
        patient.setCity("New York");
        patient.setState("NY");
        patient.setPostalCode("10017");
        patient.setBloodGroup("O+");
        patient.setMedicalRefNo("MRN-" + (2000 + savedUser.getUserId()));
        patient.setContactName("Sarah Jenkins");
        patient.setContactPhone("+1-555-0144");
        return patientRepository.save(patient);
    }
}