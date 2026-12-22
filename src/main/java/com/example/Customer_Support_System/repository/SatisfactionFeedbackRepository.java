package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.SatisfactionFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SatisfactionFeedbackRepository extends JpaRepository<SatisfactionFeedback, Integer> {

    Optional<SatisfactionFeedback> findByTicketTicketId(Integer ticketId);

    List<SatisfactionFeedback> findByPatientPatientId(Integer patientId);

    @Query("SELECT AVG(f.rating) FROM SatisfactionFeedback f")
    Double findAverageRating();

    @Query("SELECT f.rating, COUNT(f) FROM SatisfactionFeedback f GROUP BY f.rating ORDER BY f.rating")
    List<Object[]> findRatingDistribution();

    @Query("SELECT COUNT(f) FROM SatisfactionFeedback f WHERE f.rating >= :minRating")
    long countByMinRating(@Param("minRating") Integer minRating);
}
