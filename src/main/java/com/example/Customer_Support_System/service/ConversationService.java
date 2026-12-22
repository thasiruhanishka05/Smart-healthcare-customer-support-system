package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.ConversationDTO;
import com.example.Customer_Support_System.dto.MessageDTO;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

public interface ConversationService {
    ConversationDTO createConversation(String subject, Integer currentUserId);
    ConversationDTO startConversationWithStaff(Integer staffId, Integer currentUserId);
    ConversationDTO getConversationById(Integer conversationId, Integer currentUserId);
    List<ConversationDTO> getConversations(Integer currentUserId);
    MessageDTO sendMessage(Integer conversationId, String content, Boolean isInternalNote, MultipartFile file, Integer currentUserId);
    ConversationDTO linkTicket(Integer conversationId, Integer ticketId, Integer currentUserId);
    ConversationDTO closeConversation(Integer conversationId, Integer currentUserId);
    /** Assign a staff member to handle this conversation. */
    ConversationDTO assignStaff(Integer conversationId, Integer staffUserId, Integer currentUserId);
    /** Return messages sent after the given timestamp (used for polling). */
    List<MessageDTO> getMessagesSince(Integer conversationId, LocalDateTime since, Integer currentUserId);
    ConversationDTO updateConversation(Integer conversationId, ConversationDTO dto, Integer currentUserId);
    void deleteConversation(Integer conversationId, Integer currentUserId);

    MessageDTO updateMessage(Integer messageId, String content, Integer currentUserId);
    void deleteMessage(Integer messageId, Integer currentUserId);
}
