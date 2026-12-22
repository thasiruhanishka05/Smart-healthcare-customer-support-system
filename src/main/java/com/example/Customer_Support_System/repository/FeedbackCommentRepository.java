package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.FeedbackComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackCommentRepository extends JpaRepository<FeedbackComment, Long> {

    List<FeedbackComment> findByFeedback_IdOrderByCreatedAtAsc(Long feedbackId);
}
