package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MessageDTO {
    private Integer messageId;
    private Integer conversationId;
    private Integer senderId;
    private Integer receiverId;
    private String senderName;
    private String senderRole;
    private String content;
    private String messageText;
    private Boolean isInternalNote;
    private String fileName;
    private String fileType;
    private Long fileSize;
    private LocalDateTime sentAt;
    private LocalDateTime sentDateTime;
    private Boolean readStatus = true;
    private LocalDateTime editedAt;

    public String getMessageText() {
        return content != null ? content : messageText;
    }

    public void setMessageText(String messageText) {
        this.messageText = messageText;
        if (this.content == null) this.content = messageText;
    }

    public LocalDateTime getSentDateTime() {
        return sentAt != null ? sentAt : sentDateTime;
    }

    public void setSentDateTime(LocalDateTime sentDateTime) {
        this.sentDateTime = sentDateTime;
        if (this.sentAt == null) this.sentAt = sentDateTime;
    }
}
