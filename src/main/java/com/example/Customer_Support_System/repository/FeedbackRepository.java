package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    Optional<Feedback> findByServiceRequest_IdAndPatient_PatientId(Long serviceRequestId, Integer patientId);

    Optional<Feedback> findByServiceRequest_Id(Long serviceRequestId);

    List<Feedback> findByPatient_PatientIdOrderByCreatedAtDesc(Integer patientId);

    @Query("SELECT f FROM Feedback f WHERE " +
           "(f.patient IS NOT NULL AND f.patient.patientId = :patientId) OR " +
           "(f.serviceRequest IS NOT NULL AND f.serviceRequest.patient IS NOT NULL AND f.serviceRequest.patient.patientId = :patientId) " +
           "ORDER BY f.createdAt DESC")
    List<Feedback> findByPatientId(@Param("patientId") Integer patientId);

    List<Feedback> findAllByOrderByCreatedAtDesc();

    @Query("SELECT f FROM Feedback f WHERE " +
           "(:rating IS NULL OR f.rating = :rating) AND " +
           "(:departmentId IS NULL OR (f.serviceRequest.department IS NOT NULL AND f.serviceRequest.department.departmentId = :departmentId)) AND " +
           "(:fromDate IS NULL OR f.createdAt >= :fromDate) AND " +
           "(:toDate IS NULL OR f.createdAt <= :toDate) " +
           "ORDER BY f.createdAt DESC")
    List<Feedback> findWithFilters(@Param("rating") Integer rating,
                                  @Param("departmentId") Integer departmentId,
                                  @Param("fromDate") LocalDateTime fromDate,
                                  @Param("toDate") LocalDateTime toDate);

    @Query("SELECT f FROM Feedback f WHERE " +
           "((f.serviceRequest.department IS NOT NULL AND f.serviceRequest.department.departmentId = :departmentId) OR " +
           " (f.serviceRequest.assignedStaff IS NOT NULL AND f.serviceRequest.assignedStaff.id = :staffMemberId)) AND " +
           "(:rating IS NULL OR f.rating = :rating) AND " +
           "(:fromDate IS NULL OR f.createdAt >= :fromDate) AND " +
           "(:toDate IS NULL OR f.createdAt <= :toDate) " +
           "ORDER BY f.createdAt DESC")
    List<Feedback> findStaffFeedbackWithFilters(@Param("departmentId") Integer departmentId,
                                                @Param("staffMemberId") Long staffMemberId,
                                                @Param("rating") Integer rating,
                                                @Param("fromDate") LocalDateTime fromDate,
                                                @Param("toDate") LocalDateTime toDate);
}
