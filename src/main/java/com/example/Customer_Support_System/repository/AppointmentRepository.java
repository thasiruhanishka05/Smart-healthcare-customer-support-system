package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Appointment;
import com.example.Customer_Support_System.entity.Appointment.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Integer> {

    List<Appointment> findByPatientPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(Integer patientId);

    List<Appointment> findByDoctorDoctorIdOrderByAppointmentDateAscAppointmentTimeAsc(Integer doctorId);

    List<Appointment> findByLinkedTicket_TicketId(Integer ticketId);

    List<Appointment> findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate date);

    List<Appointment> findByStatusOrderByAppointmentDateAsc(AppointmentStatus status);

    @Query("SELECT a FROM Appointment a WHERE a.doctor.doctorId = :doctorId AND a.appointmentDate = :date AND a.status NOT IN ('CANCELLED')")
    List<Appointment> findActiveAppointmentsByDoctorAndDate(@Param("doctorId") Integer doctorId, @Param("date") LocalDate date);

    @Query("SELECT a FROM Appointment a WHERE a.appointmentDate BETWEEN :from AND :to ORDER BY a.appointmentDate ASC, a.appointmentTime ASC")
    List<Appointment> findByDateRange(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT COUNT(a) FROM Appointment a WHERE a.status = :status")
    long countByStatus(@Param("status") AppointmentStatus status);

    @Query("SELECT COUNT(a) FROM Appointment a WHERE a.appointmentDate BETWEEN :from AND :to")
    long countByDateRange(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT a FROM Appointment a WHERE a.appointmentDate >= :today AND a.status IN ('PENDING', 'REQUESTED', 'CONFIRMED') ORDER BY a.appointmentDate ASC, a.appointmentTime ASC")
    List<Appointment> findUpcomingAppointments(@Param("today") LocalDate today);

    @Query("SELECT a FROM Appointment a WHERE a.patient.patientId = :patientId AND a.appointmentDate >= :today AND a.status IN ('PENDING', 'REQUESTED', 'CONFIRMED') ORDER BY a.appointmentDate ASC")
    List<Appointment> findUpcomingByPatient(@Param("patientId") Integer patientId, @Param("today") LocalDate today);

    // Group-by aggregations for Admin Analytics (Task 5)
    @Query("SELECT a.status, COUNT(a) FROM Appointment a GROUP BY a.status")
    List<Object[]> countByStatusGroup();

    @Query("SELECT a.status, COUNT(a) FROM Appointment a WHERE a.appointmentDate BETWEEN :from AND :to GROUP BY a.status")
    List<Object[]> countByStatusGroupBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT COALESCE(a.doctor.department.name, 'General Support'), COUNT(a) FROM Appointment a GROUP BY a.doctor.department.name")
    List<Object[]> countByDepartmentGroup();

    @Query("SELECT COALESCE(a.doctor.department.name, 'General Support'), COUNT(a) FROM Appointment a WHERE a.appointmentDate BETWEEN :from AND :to GROUP BY a.doctor.department.name")
    List<Object[]> countByDepartmentGroupBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);

    @Query("SELECT a.appointmentDate, COUNT(a) FROM Appointment a GROUP BY a.appointmentDate ORDER BY a.appointmentDate ASC")
    List<Object[]> countOverTimeGroup();

    @Query("SELECT a.appointmentDate, COUNT(a) FROM Appointment a WHERE a.appointmentDate BETWEEN :from AND :to GROUP BY a.appointmentDate ORDER BY a.appointmentDate ASC")
    List<Object[]> countOverTimeGroupBetween(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
