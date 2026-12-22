package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.FeedbackCommentRequestDTO;
import com.example.Customer_Support_System.dto.FeedbackCommentResponseDTO;
import com.example.Customer_Support_System.dto.FeedbackRequestDTO;
import com.example.Customer_Support_System.dto.FeedbackResponseDTO;

import java.time.LocalDate;
import java.util.List;

public interface FeedbackService {

    FeedbackResponseDTO createFeedback(FeedbackRequestDTO requestDTO, Integer currentUserId);

    FeedbackResponseDTO updateFeedback(Long id, FeedbackRequestDTO requestDTO, Integer currentUserId);

    List<FeedbackResponseDTO> getMyFeedback(Integer currentUserId);

    FeedbackResponseDTO getFeedbackByRequestId(Long requestId, Integer currentUserId);

    List<FeedbackResponseDTO> getAllFeedback(Integer rating, Integer departmentId, LocalDate fromDate, LocalDate toDate, Integer currentUserId);

    FeedbackCommentResponseDTO addComment(Long feedbackId, FeedbackCommentRequestDTO requestDTO, Integer currentUserId);

    List<FeedbackCommentResponseDTO> getComments(Long feedbackId, Integer currentUserId);

    void deleteFeedback(Long id, Integer currentUserId);
}
