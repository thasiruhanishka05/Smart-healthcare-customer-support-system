package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.ConversationDTO;
import com.example.Customer_Support_System.dto.MessageDTO;
import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ConversationServiceImpl implements ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final TicketRepository ticketRepository;
    private final NotificationService notificationService;

    public ConversationServiceImpl(ConversationRepository conversationRepository,
                                   MessageRepository messageRepository,
                                   UserRepository userRepository,
                                   PatientRepository patientRepository,
                                   TicketRepository ticketRepository,
                                   NotificationService notificationService) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.ticketRepository = ticketRepository;
        this.notificationService = notificationService;
    }

    @Override
    @Transactional
    public ConversationDTO createConversation(String subject, Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        Conversation conv = new Conversation();
        conv.setSubject(subject);
        conv.setStatus(Conversation.ConversationStatus.OPEN);  // fix: use enum not string
        conv.setCreatedAt(LocalDateTime.now());
        conv.setUpdatedAt(LocalDateTime.now());

        if (currentUser.getRole() == User.Role.PATIENT) {
            Patient p = patientRepository.findById(currentUserId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient profile not found"));
            conv.setPatient(p);
        } else {
            Patient p = patientRepository.findAll().stream().findFirst()
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No patient profiles found in system"));
            conv.setPatient(p);
            conv.setAssignedStaff(currentUser);
        }

        return mapToDTO(conversationRepository.save(conv), currentUserId);
    }

    @Override
    @Transactional
    public ConversationDTO startConversationWithStaff(Integer staffId, Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (currentUser.getRole() != User.Role.PATIENT) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only patients can start conversations with staff directly");
        }

        Patient patient = patientRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient profile not found"));

        User staff = userRepository.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found"));

        // Check if conversation already exists
        java.util.Optional<Conversation> existing = conversationRepository
                .findFirstByPatientPatientIdAndAssignedStaffUserIdOrderByUpdatedAtDesc(currentUserId, staffId);

        if (existing.isPresent()) {
            return mapToDTO(existing.get(), currentUserId);
        }

        // Create new
        Conversation conv = new Conversation();
        conv.setSubject("Chat with " + staff.getFirstName() + " " + staff.getLastName());
        conv.setStatus(Conversation.ConversationStatus.OPEN);
        conv.setCreatedAt(LocalDateTime.now());
        conv.setUpdatedAt(LocalDateTime.now());
        conv.setPatient(patient);
        conv.setAssignedStaff(staff);

        return mapToDTO(conversationRepository.save(conv), currentUserId);
    }

    @Override
    public ConversationDTO getConversationById(Integer conversationId, Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        if (currentUser.getRole() == User.Role.PATIENT && !conv.getPatient().getPatientId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot access other patient's conversations");
        }

        return mapToDTO(conv, currentUserId);
    }

    @Override
    public List<ConversationDTO> getConversations(Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        List<Conversation> list;
        if (currentUser.getRole() == User.Role.PATIENT) {
            list = conversationRepository.findByPatientPatientIdOrderByUpdatedAtDesc(currentUserId);
        } else {
            list = conversationRepository.findAllByOrderByUpdatedAtDesc();
        }

        return list.stream().map(c -> mapToDTO(c, currentUserId)).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public MessageDTO sendMessage(Integer conversationId, String content, Boolean isInternalNote, MultipartFile file, Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        boolean isPatient = currentUser.getRole() == User.Role.PATIENT;
        if (isPatient && !conv.getPatient().getPatientId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot message in this conversation");
        }

        if (isPatient && Boolean.TRUE.equals(isInternalNote)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Patients cannot add internal notes");
        }

        Message msg = new Message();
        msg.setConversation(conv);
        msg.setSender(currentUser);
        msg.setSenderName(currentUser.getFirstName() + " " + currentUser.getLastName());
        msg.setSenderRole(currentUser.getRole().name());
        msg.setContent(content);
        msg.setIsInternalNote(Boolean.TRUE.equals(isInternalNote));
        msg.setSentAt(LocalDateTime.now());

        if (file != null && !file.isEmpty()) {
            msg.setFileName(file.getOriginalFilename());
            msg.setFileType(file.getContentType());
            msg.setFileSize(file.getSize());
        }

        Message saved = messageRepository.save(msg);

        // Update conversation timestamp
        conv.setUpdatedAt(LocalDateTime.now());
        
        // Auto-assign to staff if a staff member replies to an unassigned conversation
        if (!isPatient && conv.getAssignedStaff() == null) {
            conv.setAssignedStaff(currentUser);
        }
        conversationRepository.save(conv);

        // Fire notification to the other party (skip for internal notes — patient won't see them)
        if (!Boolean.TRUE.equals(isInternalNote)) {
            String senderName = currentUser.getFirstName() + " " + currentUser.getLastName();
            if (isPatient) {
                // Notify assigned staff (if any), or do nothing (staff will see in queue)
                if (conv.getAssignedStaff() != null) {
                    notificationService.newMessage(conv.getAssignedStaff().getUserId(),
                            conv.getConversationId(), senderName);
                }
            } else {
                // Staff replied — notify patient
                notificationService.newMessage(conv.getPatient().getPatientId(),
                        conv.getConversationId(), senderName);
            }
        }

        return mapToMessageDTO(saved);
    }

    @Override
    @Transactional
    public ConversationDTO linkTicket(Integer conversationId, Integer ticketId, Integer currentUserId) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
                
        conv.setLinkedTicket(ticket);
        conv.setUpdatedAt(LocalDateTime.now());
        
        return mapToDTO(conversationRepository.save(conv), currentUserId);
    }

    @Override
    @Transactional
    public ConversationDTO assignStaff(Integer conversationId, Integer staffUserId, Integer currentUserId) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        User staff = userRepository.findById(staffUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff user not found"));

        conv.setAssignedStaff(staff);
        conv.setUpdatedAt(LocalDateTime.now());
        return mapToDTO(conversationRepository.save(conv), currentUserId);
    }

    @Override
    public List<MessageDTO> getMessagesSince(Integer conversationId, LocalDateTime since, Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));

        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        boolean isPatient = currentUser.getRole() == User.Role.PATIENT;
        if (isPatient && !conv.getPatient().getPatientId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        List<Message> messages = isPatient
                ? messageRepository.findPublicMessagesByConversation(conversationId)
                : messageRepository.findAllMessagesByConversation(conversationId);

        return messages.stream()
                .filter(m -> since == null || m.getSentAt().isAfter(since))
                .map(this::mapToMessageDTO)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ConversationDTO closeConversation(Integer conversationId, Integer currentUserId) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
                
        conv.setStatus(Conversation.ConversationStatus.CLOSED);  // fix: use enum not string
        conv.setUpdatedAt(LocalDateTime.now());
        
        return mapToDTO(conversationRepository.save(conv), currentUserId);
    }

    @Override
    @Transactional
    public ConversationDTO updateConversation(Integer conversationId, ConversationDTO dto, Integer currentUserId) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));
        
        if (dto.getSubject() != null) {
            conv.setSubject(dto.getSubject());
        }
        if (dto.getStatus() != null) {
            try {
                conv.setStatus(Conversation.ConversationStatus.valueOf(dto.getStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                // Ignore invalid
            }
        }
        conv.setUpdatedAt(LocalDateTime.now());
        return mapToDTO(conversationRepository.save(conv), currentUserId);
    }

    @Override
    @Transactional
    public void deleteConversation(Integer conversationId, Integer currentUserId) {
        Conversation conv = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conversation not found"));

        if (currentUserId != null) {
            User currentUser = userRepository.findById(currentUserId).orElse(null);
            if (currentUser != null && currentUser.getRole() == User.Role.PATIENT) {
                if (conv.getPatient() == null || !conv.getPatient().getPatientId().equals(currentUser.getUserId())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot delete another patient's conversation.");
                }
            }
        }

        conversationRepository.delete(conv);
        conversationRepository.flush();
    }

    private ConversationDTO mapToDTO(Conversation conv, Integer currentUserId) {
        ConversationDTO dto = new ConversationDTO();
        dto.setConversationId(conv.getConversationId());
        
        if (conv.getPatient() != null) {
            dto.setPatientId(conv.getPatient().getPatientId());
            User pUser = conv.getPatient().getUser();
            if (pUser != null) {
                dto.setPatientName(pUser.getFirstName() + " " + pUser.getLastName());
            } else if (conv.getPatient().getContactName() != null) {
                dto.setPatientName(conv.getPatient().getContactName());
            } else {
                dto.setPatientName("Patient #" + conv.getPatient().getPatientId());
            }
        }
        
        dto.setSubject(conv.getSubject());
        dto.setStatus(conv.getStatus() != null ? conv.getStatus().name() : "OPEN");
        
        if (conv.getAssignedStaff() != null) {
            dto.setAssignedStaffId(conv.getAssignedStaff().getUserId());
            dto.setAssignedStaffName(conv.getAssignedStaff().getFirstName() + " " + conv.getAssignedStaff().getLastName());
        }
        
        if (conv.getLinkedTicket() != null) {
            dto.setLinkedTicketId(conv.getLinkedTicket().getTicketId());
            dto.setLinkedTicketSubject(conv.getLinkedTicket().getSubject());
        }
        
        dto.setCreatedAt(conv.getCreatedAt());
        dto.setUpdatedAt(conv.getUpdatedAt());

        // Fetch messages depending on user role
        User currentUser = userRepository.findById(currentUserId).orElse(null);
        boolean isPatient = currentUser != null && currentUser.getRole() == User.Role.PATIENT;
        
        List<Message> msgs = isPatient 
            ? messageRepository.findPublicMessagesByConversation(conv.getConversationId())
            : messageRepository.findAllMessagesByConversation(conv.getConversationId());
            
        dto.setMessages(msgs.stream().map(this::mapToMessageDTO).collect(Collectors.toList()));
        dto.setUnreadCount(msgs.size()); // simplified — tracks total message count
        
        if (!msgs.isEmpty()) {
            Message last = msgs.get(msgs.size() - 1);
            String content = last.getContent();
            dto.setLastMessagePreview(content != null && content.length() > 50 ? content.substring(0, 50) + "..." : content);
        }
        
        return dto;
    }

    @Override
    @Transactional
    public MessageDTO updateMessage(Integer messageId, String content, Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        Message msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (!msg.getSender().getUserId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own messages");
        }

        if (content == null || content.trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message content cannot be empty");
        }
        if (content.length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message content exceeds max length of 2000 characters");
        }

        msg.setContent(content.trim());
        msg.setEditedAt(LocalDateTime.now());
        return mapToMessageDTO(messageRepository.save(msg));
    }

    @Override
    @Transactional
    public void deleteMessage(Integer messageId, Integer currentUserId) {
        if (currentUserId == null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);

        Message msg = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found"));

        if (!msg.getSender().getUserId().equals(currentUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own messages");
        }

        messageRepository.delete(msg);
        messageRepository.flush();
    }

    private MessageDTO mapToMessageDTO(Message msg) {
        MessageDTO dto = new MessageDTO();
        dto.setMessageId(msg.getMessageId());
        dto.setConversationId(msg.getConversation().getConversationId());
        
        if (msg.getSender() != null) {
            dto.setSenderId(msg.getSender().getUserId());
            dto.setSenderName(msg.getSender().getFirstName() + " " + msg.getSender().getLastName());
            dto.setSenderRole(msg.getSender().getRole().name());
        }

        if (msg.getConversation() != null) {
            if (msg.getSender() != null && msg.getSender().getRole() == User.Role.PATIENT) {
                if (msg.getConversation().getAssignedStaff() != null) {
                    dto.setReceiverId(msg.getConversation().getAssignedStaff().getUserId());
                }
            } else if (msg.getConversation().getPatient() != null) {
                dto.setReceiverId(msg.getConversation().getPatient().getPatientId());
            }
        }
        
        dto.setEditedAt(msg.getEditedAt());
        dto.setContent(msg.getContent());
        dto.setMessageText(msg.getContent());

        dto.setIsInternalNote(msg.getIsInternalNote());
        dto.setFileName(msg.getFileName());
        dto.setFileType(msg.getFileType());
        dto.setFileSize(msg.getFileSize());
        dto.setSentAt(msg.getSentAt());
        dto.setSentDateTime(msg.getSentAt());
        dto.setReadStatus(msg.getReadStatus() != null ? msg.getReadStatus() : true);
        
        return dto;
    }
}
