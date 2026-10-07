package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketRepository extends JpaRepository<Ticket, Integer> {

    // Find all tickets submitted by a specific patient (for "Case History")
    List<Ticket> findByPatient_PatientId(Integer patientId);

    // Find all active (non-deleted) tickets for a patient
    List<Ticket> findByPatient_PatientIdAndIsDeletedFalse(Integer patientId);

    // Find all active (non-deleted) tickets
    List<Ticket> findAllByIsDeletedFalse(org.springframework.data.domain.Sort sort);

    // Find active ticket by ID
    java.util.Optional<Ticket> findByTicketIdAndIsDeletedFalse(Integer ticketId);

    // Find ticket by reqRefNo case-insensitively
    java.util.Optional<Ticket> findByReqRefNoIgnoreCase(String reqRefNo);

    // Find all tickets with a specific status (e.g., all "Open" tickets)
    List<Ticket> findByStatus_StatusId(Integer statusId);
    List<Ticket> findByStatus_StatusIdAndIsDeletedFalse(Integer statusId);

    // Find all tickets in a specific category
    List<Ticket> findByCategory_CategoryId(Integer categoryId);
    List<Ticket> findByCategory_CategoryIdAndIsDeletedFalse(Integer categoryId);

    // Find all tickets assigned to a specific staff member
    List<Ticket> findByAssignedStaff_UserId(Integer staffId);
    List<Ticket> findByAssignedStaff_UserIdAndIsDeletedFalse(Integer staffId);

    // Group-by aggregations for Admin Analytics (Task 5)
    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(t.status.statusName, 'Pending'), COUNT(t) FROM Ticket t WHERE t.isDeleted = false GROUP BY t.status.statusName")
    List<Object[]> countByStatusGroup();

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(t.status.statusName, 'Pending'), COUNT(t) FROM Ticket t WHERE t.isDeleted = false AND t.createdAt >= :startDate AND t.createdAt <= :endDate GROUP BY t.status.statusName")
    List<Object[]> countByStatusGroupBetween(@org.springframework.data.repository.query.Param("startDate") java.time.LocalDateTime startDate, @org.springframework.data.repository.query.Param("endDate") java.time.LocalDateTime endDate);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(t.category.name, 'General'), COUNT(t) FROM Ticket t WHERE t.isDeleted = false GROUP BY t.category.name")
    List<Object[]> countByCategoryGroup();

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(t.category.name, 'General'), COUNT(t) FROM Ticket t WHERE t.isDeleted = false AND t.createdAt >= :startDate AND t.createdAt <= :endDate GROUP BY t.category.name")
    List<Object[]> countByCategoryGroupBetween(@org.springframework.data.repository.query.Param("startDate") java.time.LocalDateTime startDate, @org.springframework.data.repository.query.Param("endDate") java.time.LocalDateTime endDate);

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(t.department.name, 'Unassigned'), COUNT(t) FROM Ticket t WHERE t.isDeleted = false GROUP BY t.department.name")
    List<Object[]> countByDepartmentGroup();

    @org.springframework.data.jpa.repository.Query("SELECT COALESCE(t.department.name, 'Unassigned'), COUNT(t) FROM Ticket t WHERE t.isDeleted = false AND t.createdAt >= :startDate AND t.createdAt <= :endDate GROUP BY t.department.name")
    List<Object[]> countByDepartmentGroupBetween(@org.springframework.data.repository.query.Param("startDate") java.time.LocalDateTime startDate, @org.springframework.data.repository.query.Param("endDate") java.time.LocalDateTime endDate);

    @org.springframework.data.jpa.repository.Query("SELECT CAST(t.createdAt AS LocalDate), COUNT(t) FROM Ticket t WHERE t.isDeleted = false GROUP BY CAST(t.createdAt AS LocalDate) ORDER BY CAST(t.createdAt AS LocalDate) ASC")
    List<Object[]> countOverTimeGroup();

    @org.springframework.data.jpa.repository.Query("SELECT CAST(t.createdAt AS LocalDate), COUNT(t) FROM Ticket t WHERE t.isDeleted = false AND t.createdAt >= :startDate AND t.createdAt <= :endDate GROUP BY CAST(t.createdAt AS LocalDate) ORDER BY CAST(t.createdAt AS LocalDate) ASC")
    List<Object[]> countOverTimeGroupBetween(@org.springframework.data.repository.query.Param("startDate") java.time.LocalDateTime startDate, @org.springframework.data.repository.query.Param("endDate") java.time.LocalDateTime endDate);
}