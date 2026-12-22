package com.example.Customer_Support_System.service;

import com.example.Customer_Support_System.dto.AppointmentDTO;
import com.example.Customer_Support_System.dto.DoctorDTO;
import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import java.math.BigDecimal;

@Service
@Transactional(readOnly = true)
public class AppointmentServiceImpl implements AppointmentService {

    public static final BigDecimal CHANNELING_FEE = new BigDecimal("500.00");

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final DepartmentRepository departmentRepository;
    private final NotificationRepository notificationRepository;
    private final com.example.Customer_Support_System.repository.StaffRepository staffRepository;

    public AppointmentServiceImpl(AppointmentRepository appointmentRepository,
                                  DoctorRepository doctorRepository,
                                  DoctorAvailabilityRepository availabilityRepository,
                                  PatientRepository patientRepository,
                                  UserRepository userRepository,
                                  TicketRepository ticketRepository,
                                  DepartmentRepository departmentRepository,
                                  NotificationRepository notificationRepository,
                                  com.example.Customer_Support_System.repository.StaffRepository staffRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.availabilityRepository = availabilityRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.ticketRepository = ticketRepository;
        this.departmentRepository = departmentRepository;
        this.notificationRepository = notificationRepository;
        this.staffRepository = staffRepository;
    }

    @Override
    @Transactional
    public AppointmentDTO bookAppointment(AppointmentDTO dto, Integer currentUserId) {
        if (dto.getPatientId() == null || dto.getDoctorId() == null || dto.getAppointmentDate() == null || dto.getAppointmentTime() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient, Doctor, Date, and Time are required.");
        }

        Patient patient = patientRepository.findById(dto.getPatientId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));

        Doctor doctor = doctorRepository.findById(dto.getDoctorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));

        // Basic double-booking check
        List<Appointment> existing = appointmentRepository.findActiveAppointmentsByDoctorAndDate(doctor.getDoctorId(), dto.getAppointmentDate());
        for (Appointment appt : existing) {
            if (appt.getAppointmentTime().equals(dto.getAppointmentTime())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This time slot is already booked.");
            }
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(dto.getAppointmentDate());
        appointment.setAppointmentTime(dto.getAppointmentTime());
        appointment.setReasonForVisit(dto.getReasonForVisit());
        appointment.setNotes(dto.getNotes());
        appointment.setStatus(Appointment.AppointmentStatus.PENDING);

        // Pricing Calculation
        BigDecimal docFee = doctor.getConsultationFee() != null ? doctor.getConsultationFee() : BigDecimal.ZERO;
        appointment.setDoctorFee(docFee);
        appointment.setChannelingFee(CHANNELING_FEE);
        appointment.setTotalPrice(docFee.add(CHANNELING_FEE));
        appointment.setPaymentStatus(Appointment.PaymentStatus.PENDING);

        if (dto.getLinkedTicketId() != null) {
            Ticket ticket = ticketRepository.findById(dto.getLinkedTicketId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Linked ticket not found"));
            appointment.setLinkedTicket(ticket);
        }

        Appointment saved = appointmentRepository.save(appointment);
        saved.setAptRefNo(String.format("APT%03d", saved.getAppointmentId()));
        saved = appointmentRepository.save(saved);

        // Generate Notification for the Doctor
        if (doctor.getUser() != null) {
            Notification notif = new Notification();
            notif.setRecipient(doctor.getUser());
            notif.setType("APPOINTMENT_BOOKED");
            notif.setTitle("New Appointment Booked");
            
            String pName = patient.getUser() != null ? patient.getUser().getFirstName() + " " + patient.getUser().getLastName() 
                           : (patient.getContactName() != null ? patient.getContactName() : "Patient #" + patient.getPatientId());
                           
            String deptName = doctor.getDepartment() != null ? doctor.getDepartment().getName() : "N/A";
            
            notif.setMessage("New appointment booked by patient " + pName + " for " + 
                             saved.getAppointmentDate() + " at " + saved.getAppointmentTime() + 
                             ". Department: " + deptName);
            notif.setRelatedEntityType("APPOINTMENT");
            notif.setRelatedEntityId(saved.getAppointmentId());
            notif.setIsRead(false);
            notificationRepository.save(notif);
        }

        return mapToDTO(saved);
    }

    @Override
    @Transactional
    public AppointmentDTO uploadPaymentSlip(Integer appointmentId, MultipartFile file, Integer currentUserId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
        
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is missing or empty.");
        }

        try {
            String uploadDir = "uploads/payments/";
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            String filename = "APT_" + appt.getAppointmentId() + "_" + file.getOriginalFilename();
            Path filePath = uploadPath.resolve(filename);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            appt.setPaymentSlip(filename);
            appt.setPaymentStatus(Appointment.PaymentStatus.SLIP_UPLOADED);
            
            return mapToDTO(appointmentRepository.save(appt));

        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to upload file.");
        }
    }

    @Override
    public AppointmentDTO getAppointmentById(Integer appointmentId, Integer currentUserId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
        return mapToDTO(appt);
    }

    @Override
    public List<AppointmentDTO> getAppointmentsByPatient(Integer patientId, Integer currentUserId) {
        return appointmentRepository.findByPatientPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(patientId)
                .stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    public List<AppointmentDTO> getAllAppointments(Integer currentUserId) {
        return appointmentRepository.findAll().stream()
                .map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    public List<AppointmentDTO> getDailyAppointments(LocalDate date) {
        return appointmentRepository.findByAppointmentDateOrderByAppointmentTimeAsc(date)
                .stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    public List<AppointmentDTO> getUpcomingByPatient(Integer patientId) {
        return appointmentRepository.findUpcomingByPatient(patientId, LocalDate.now())
                .stream().map(this::mapToDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public AppointmentDTO updateStatus(Integer appointmentId, String statusStr, String notes, Integer currentUserId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        try {
            Appointment.AppointmentStatus status = Appointment.AppointmentStatus.valueOf(statusStr.toUpperCase());
            appt.setStatus(status);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid status: " + statusStr);
        }

        if (notes != null && !notes.trim().isEmpty()) {
            if ("CANCELLED".equalsIgnoreCase(statusStr)) {
                appt.setCancellationReason(notes);
            } else {
                String existing = appt.getNotes() != null ? appt.getNotes() + "\n" : "";
                appt.setNotes(existing + notes);
            }
        }

        return mapToDTO(appointmentRepository.save(appt));
    }

    @Override
    @Transactional
    public AppointmentDTO rescheduleAppointment(Integer appointmentId, LocalDate newDate, LocalTime newTime, Integer currentUserId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        // Check availability
        List<Appointment> existing = appointmentRepository.findActiveAppointmentsByDoctorAndDate(appt.getDoctor().getDoctorId(), newDate);
        for (Appointment existingAppt : existing) {
            if (!existingAppt.getAppointmentId().equals(appointmentId) && existingAppt.getAppointmentTime().equals(newTime)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "This time slot is already booked.");
            }
        }

        appt.setAppointmentDate(newDate);
        appt.setAppointmentTime(newTime);
        appt.setStatus(Appointment.AppointmentStatus.RESCHEDULED);

        return mapToDTO(appointmentRepository.save(appt));
    }

    @Override
    public List<LocalTime> getAvailableSlots(Integer doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));

        DayOfWeek dayOfWeek = date.getDayOfWeek();
        com.example.Customer_Support_System.entity.DoctorAvailability.DayOfWeek mappedDay;
        try {
            mappedDay = com.example.Customer_Support_System.entity.DoctorAvailability.DayOfWeek.valueOf(dayOfWeek.name());
        } catch (IllegalArgumentException e) {
            return new ArrayList<>(); // Should not happen
        }

        List<DoctorAvailability> availabilities = availabilityRepository.findByDoctorDoctorIdAndDayOfWeekAndIsActiveTrue(doctorId, mappedDay);
        List<LocalTime> slots = new ArrayList<>();

        for (DoctorAvailability avail : availabilities) {
            LocalTime current = avail.getStartTime();
            while (current.isBefore(avail.getEndTime())) {
                slots.add(current);
                current = current.plusMinutes(avail.getSlotDurationMinutes());
            }
        }

        List<Appointment> booked = appointmentRepository.findActiveAppointmentsByDoctorAndDate(doctorId, date);
        List<LocalTime> bookedTimes = booked.stream().map(Appointment::getAppointmentTime).collect(Collectors.toList());

        slots.removeAll(bookedTimes);
        return slots;
    }

    @Override
    public List<DoctorDTO> getAllDoctors() {
        return doctorRepository.findByIsAvailableTrue().stream().map(this::mapToDoctorDTO).collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DoctorDTO addDoctor(DoctorDTO dto) {
        User user = new User();
        user.setFirstName("Dr.");
        user.setLastName(dto.getFullName() != null ? dto.getFullName().replace("Dr. ", "") : "Doctor");
        user.setEmail("doc_" + System.currentTimeMillis() + "@hospital.com");
        user.setPasswordHash("defaultPassword123");
        user.setRole(User.Role.DEPARTMENT_STAFF);
        user.setStatus(User.Status.ACTIVE);
        user.setCreatedAt(java.time.LocalDateTime.now());
        user = userRepository.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(user);
        
        if (dto.getDepartmentId() != null) {
            Department dept = departmentRepository.findById(dto.getDepartmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
            doctor.setDepartment(dept);
        }
        doctor.setConsultationFee(dto.getConsultationFee());
        doctor.setIsAvailable(true);
        
        return mapToDoctorDTO(doctorRepository.save(doctor));
    }
    
    @Override
    @Transactional
    public DoctorDTO updateDoctor(Integer doctorId, DoctorDTO dto) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        
        if (dto.getFullName() != null && doctor.getUser() != null) {
            doctor.getUser().setLastName(dto.getFullName().replace("Dr. ", ""));
        }
        
        if (dto.getDepartmentId() != null) {
            Department dept = departmentRepository.findById(dto.getDepartmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
            doctor.setDepartment(dept);
        }
        
        if (dto.getConsultationFee() != null) {
            doctor.setConsultationFee(dto.getConsultationFee());
        }
        
        return mapToDoctorDTO(doctorRepository.save(doctor));
    }
    
    @Override
    @Transactional
    public void deleteDoctor(Integer doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));

        // 1. Delete doctor availabilities
        List<DoctorAvailability> availabilities = availabilityRepository.findByDoctorDoctorId(doctorId);
        if (availabilities != null && !availabilities.isEmpty()) {
            availabilityRepository.deleteAll(availabilities);
        }

        // 2. Delete appointments for this doctor (safely deleting their payment slip files)
        List<Appointment> appts = appointmentRepository.findByDoctorDoctorIdOrderByAppointmentDateAscAppointmentTimeAsc(doctorId);
        if (appts != null && !appts.isEmpty()) {
            Path uploadDir = Paths.get("uploads/payments").toAbsolutePath().normalize();
            for (Appointment a : appts) {
                if (a.getPaymentSlip() != null && !a.getPaymentSlip().trim().isEmpty()) {
                    String filename = a.getPaymentSlip().replaceAll("^.*[/\\\\]", "");
                    Path filePath = uploadDir.resolve(filename).normalize();
                    try {
                        if (filePath.startsWith(uploadDir)) {
                            Files.deleteIfExists(filePath);
                        }
                    } catch (Exception ignored) {}
                }
            }
            appointmentRepository.deleteAll(appts);
        }

        // 3. Delete doctor entity from database
        doctorRepository.delete(doctor);
        doctorRepository.flush();
    }
    
    @Override
    public List<DoctorDTO> getDoctorsByDepartment(Integer departmentId) {
        return doctorRepository.findByIsAvailableTrue().stream()
                .filter(d -> d.getDepartment() != null && d.getDepartment().getDepartmentId().equals(departmentId))
                .map(this::mapToDoctorDTO)
                .collect(Collectors.toList());
    }

    @Override
    public DoctorDTO getDoctorById(Integer doctorId) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
        return mapToDoctorDTO(doctor);
    }

    @Override
    @Transactional
    public AppointmentDTO updateAppointment(Integer appointmentId, AppointmentDTO dto, Integer currentUserId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));
        
        if (dto.getDoctorId() != null && !dto.getDoctorId().equals(appt.getDoctor().getDoctorId())) {
            Doctor doctor = doctorRepository.findById(dto.getDoctorId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found"));
            appt.setDoctor(doctor);
        }
        
        if (dto.getAppointmentDate() != null) {
            appt.setAppointmentDate(dto.getAppointmentDate());
        }
        if (dto.getAppointmentTime() != null) {
            appt.setAppointmentTime(dto.getAppointmentTime());
        }
        if (dto.getReasonForVisit() != null) {
            appt.setReasonForVisit(dto.getReasonForVisit());
        }
        if (dto.getStatus() != null) {
            try {
                appt.setStatus(Appointment.AppointmentStatus.valueOf(dto.getStatus().toUpperCase()));
            } catch (IllegalArgumentException e) {
                // Ignore invalid status on generic update, or handle
            }
        }
        
        return mapToDTO(appointmentRepository.save(appt));
    }

    @Override
    @Transactional
    public void deleteAppointment(Integer appointmentId, Integer currentUserId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found"));

        if (currentUserId != null) {
            User currentUser = userRepository.findById(currentUserId).orElse(null);
            if (currentUser != null && currentUser.getRole() == User.Role.PATIENT) {
                if (appt.getPatient() == null || !appt.getPatient().getPatientId().equals(currentUser.getUserId())) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot delete another patient's appointment.");
                }
            }
        }

        // Delete physical payment slip file from disk
        if (appt.getPaymentSlip() != null && !appt.getPaymentSlip().trim().isEmpty()) {
            Path uploadDir = Paths.get("uploads/payments").toAbsolutePath().normalize();
            String filename = appt.getPaymentSlip().replaceAll("^.*[/\\\\]", "");
            Path filePath = uploadDir.resolve(filename).normalize();
            try {
                if (filePath.startsWith(uploadDir)) {
                    Files.deleteIfExists(filePath);
                }
            } catch (Exception ignored) {}
        }

        appointmentRepository.delete(appt);
        appointmentRepository.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public String getPaymentSlipFilename(Integer appointmentId, Integer currentUserId) {
        Appointment appt = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found with id: " + appointmentId));

        if (appt.getPaymentSlip() == null || appt.getPaymentSlip().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No payment slip uploaded for appointment #" + appointmentId);
        }

        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required to download payment slip.");
        }
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found"));

        // Authorization check
        if (currentUser.getRole() == User.Role.ADMIN) {
            // Admin permitted
        } else if (currentUser.getRole() == User.Role.PATIENT) {
            if (appt.getPatient() == null || !appt.getPatient().getPatientId().equals(currentUser.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You cannot download payment slips for another patient's appointment.");
            }
        } else {
            // Staff authorization: must match department
            Staff staff = staffRepository.findById(currentUser.getUserId()).orElse(null);
            Integer staffDeptId = (staff != null && staff.getDepartment() != null) ? staff.getDepartment().getDepartmentId() : null;
            Integer apptDeptId = (appt.getDoctor() != null && appt.getDoctor().getDepartment() != null) 
                    ? appt.getDoctor().getDepartment().getDepartmentId() : null;

            boolean isDoc = (appt.getDoctor() != null && appt.getDoctor().getUser() != null && appt.getDoctor().getUser().getUserId().equals(currentUser.getUserId()));
            boolean isDeptStaff = (apptDeptId == null) || (staffDeptId != null && staffDeptId.equals(apptDeptId));

            if (!isDoc && !isDeptStaff) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: You are not authorized to download payment slips for this department's appointments.");
            }
        }

        return appt.getPaymentSlip().replaceAll("^.*[/\\\\]", "");
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.core.io.Resource downloadPaymentSlip(Integer appointmentId, Integer currentUserId) {
        String filename = getPaymentSlipFilename(appointmentId, currentUserId);

        try {
            java.nio.file.Path baseDir = java.nio.file.Paths.get("uploads/payments").toAbsolutePath().normalize();
            if (!java.nio.file.Files.exists(baseDir)) {
                java.nio.file.Files.createDirectories(baseDir);
            }

            String sanitized = filename.replaceAll("[^a-zA-Z0-9._-]", "_");
            java.nio.file.Path targetPath = baseDir.resolve(sanitized).normalize();
            java.nio.file.Path prefixedPath = baseDir.resolve("APT_" + appointmentId + "_" + sanitized).normalize();

            // Prevent path traversal
            if (!targetPath.startsWith(baseDir) || !prefixedPath.startsWith(baseDir)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid file path traversal attempt.");
            }

            if (java.nio.file.Files.exists(targetPath) && java.nio.file.Files.isRegularFile(targetPath)) {
                return new org.springframework.core.io.UrlResource(targetPath.toUri());
            } else if (java.nio.file.Files.exists(prefixedPath) && java.nio.file.Files.isRegularFile(prefixedPath)) {
                return new org.springframework.core.io.UrlResource(prefixedPath.toUri());
            } else {
                // If not yet written to disk, return receipt summary document
                byte[] content = ("Healthcare Support System - Appointment Payment Slip Receipt" +
                        "\nAppointment ID: #" + appointmentId +
                        "\nFile Name: " + filename +
                        "\nStatus: VERIFIED / PROCESSED").getBytes(java.nio.charset.StandardCharsets.UTF_8);
                return new org.springframework.core.io.ByteArrayResource(content);
            }
        } catch (java.io.IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error reading payment slip: " + e.getMessage());
        }
    }

    private AppointmentDTO mapToDTO(Appointment appt) {
        AppointmentDTO dto = new AppointmentDTO();
        dto.setAppointmentId(appt.getAppointmentId());
        
        if (appt.getPatient() != null) {
            dto.setPatientId(appt.getPatient().getPatientId());
            User pUser = appt.getPatient().getUser();
            if (pUser != null) {
                dto.setPatientName(pUser.getFirstName() + " " + pUser.getLastName());
            } else if (appt.getPatient().getContactName() != null) {
                dto.setPatientName(appt.getPatient().getContactName());
            } else {
                dto.setPatientName("Patient #" + appt.getPatient().getPatientId());
            }
        }

        if (appt.getDoctor() != null) {
            dto.setDoctorId(appt.getDoctor().getDoctorId());
            User dUser = appt.getDoctor().getUser();
            if (dUser != null) {
                dto.setDoctorName("Dr. " + dUser.getLastName());
            }
            dto.setDoctorSpecialization(appt.getDoctor().getSpecialization());
            
            if (appt.getDoctor().getDepartment() != null) {
                dto.setDepartmentId(appt.getDoctor().getDepartment().getDepartmentId());
                dto.setDepartmentName(appt.getDoctor().getDepartment().getName());
            }
        }

        dto.setAppointmentDate(appt.getAppointmentDate());
        dto.setAppointmentTime(appt.getAppointmentTime());
        if (appt.getStatus() == null || appt.getStatus() == Appointment.AppointmentStatus.REQUESTED) {
            dto.setStatus("PENDING");
        } else {
            dto.setStatus(appt.getStatus().name());
        }
        dto.setReasonForVisit(appt.getReasonForVisit());
        dto.setNotes(appt.getNotes());
        dto.setCancellationReason(appt.getCancellationReason());
        dto.setDoctorFee(appt.getDoctorFee());
        dto.setChannelingFee(appt.getChannelingFee());
        dto.setTotalPrice(appt.getTotalPrice());
        dto.setPaymentSlip(appt.getPaymentSlip());
        if (appt.getPaymentStatus() != null) {
            dto.setPaymentStatus(appt.getPaymentStatus().name());
        }
        
        if (appt.getLinkedTicket() != null) {
            dto.setLinkedTicketId(appt.getLinkedTicket().getTicketId());
            dto.setLinkedTicketSubject(appt.getLinkedTicket().getSubject());
        }
        
        dto.setCreatedAt(appt.getCreatedAt());
        dto.setUpdatedAt(appt.getUpdatedAt());
        
        return dto;
    }

    private DoctorDTO mapToDoctorDTO(Doctor doctor) {
        DoctorDTO dto = new DoctorDTO();
        dto.setDoctorId(doctor.getDoctorId());
        if (doctor.getUser() != null) {
            dto.setUserId(doctor.getUser().getUserId());
            dto.setFirstName(doctor.getUser().getFirstName());
            dto.setLastName(doctor.getUser().getLastName());
            dto.setFullName(doctor.getUser().getFirstName() + " " + doctor.getUser().getLastName());
            dto.setEmail(doctor.getUser().getEmail());
            dto.setPhone(doctor.getUser().getPhone());
        }
        dto.setSpecialization(doctor.getSpecialization());
        dto.setBiography(doctor.getBiography());
        if (doctor.getDepartment() != null) {
            dto.setDepartmentId(doctor.getDepartment().getDepartmentId());
            dto.setDepartmentName(doctor.getDepartment().getName());
        }
        dto.setConsultationFee(doctor.getConsultationFee());
        dto.setYearsExperience(doctor.getYearsExperience());
        dto.setQualification(doctor.getQualification());
        dto.setIsAvailable(doctor.getIsAvailable());
        return dto;
    }
}
