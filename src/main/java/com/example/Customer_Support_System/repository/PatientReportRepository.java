package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.PatientReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PatientReportRepository extends JpaRepository<PatientReport, Long> {

    List<PatientReport> findByCreatedBy_UserIdOrderByCreatedAtDesc(Integer staffUserId);

    @Query("SELECT r FROM PatientReport r WHERE r.createdBy.userId = :staffUserId AND (:patientId IS NULL OR r.patient.userId = :patientId) ORDER BY r.createdAt DESC")
    List<PatientReport> findByCreatedByAndPatientId(@Param("staffUserId") Integer staffUserId, @Param("patientId") Integer patientId);

    List<PatientReport> findByPatient_UserIdOrderByCreatedAtDesc(Integer patientUserId);

    List<PatientReport> findByServiceRequest_Id(Long serviceRequestId);
}
