package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.AppointmentDTO;
import com.example.Customer_Support_System.dto.DoctorDTO;

import org.springframework.web.multipart.MultipartFile;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentService {
    AppointmentDTO bookAppointment(AppointmentDTO dto, Integer currentUserId);
    AppointmentDTO uploadPaymentSlip(Integer appointmentId, MultipartFile file, Integer currentUserId);
    AppointmentDTO getAppointmentById(Integer appointmentId, Integer currentUserId);
    List<AppointmentDTO> getAppointmentsByPatient(Integer patientId, Integer currentUserId);
    List<AppointmentDTO> getAllAppointments(Integer currentUserId);
    List<AppointmentDTO> getDailyAppointments(LocalDate date);
    List<AppointmentDTO> getUpcomingByPatient(Integer patientId);
    AppointmentDTO updateStatus(Integer appointmentId, String status, String notes, Integer currentUserId);
    AppointmentDTO rescheduleAppointment(Integer appointmentId, LocalDate newDate, LocalTime newTime, Integer currentUserId);
    List<LocalTime> getAvailableSlots(Integer doctorId, LocalDate date);
    List<DoctorDTO> getAllDoctors();
    DoctorDTO getDoctorById(Integer doctorId);
    DoctorDTO addDoctor(DoctorDTO dto);
    DoctorDTO updateDoctor(Integer doctorId, DoctorDTO dto);
    void deleteDoctor(Integer doctorId);
    List<DoctorDTO> getDoctorsByDepartment(Integer departmentId);
    AppointmentDTO updateAppointment(Integer appointmentId, AppointmentDTO dto, Integer currentUserId);
    void deleteAppointment(Integer appointmentId, Integer currentUserId);
    org.springframework.core.io.Resource downloadPaymentSlip(Integer appointmentId, Integer currentUserId);
    String getPaymentSlipFilename(Integer appointmentId, Integer currentUserId);
}
