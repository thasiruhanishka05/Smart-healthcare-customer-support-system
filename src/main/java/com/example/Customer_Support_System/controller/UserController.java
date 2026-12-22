package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.UserProfileDTO;
import com.example.Customer_Support_System.entity.Department;
import com.example.Customer_Support_System.entity.Patient;
import com.example.Customer_Support_System.entity.Staff;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.DepartmentRepository;
import com.example.Customer_Support_System.repository.PatientRepository;
import com.example.Customer_Support_System.repository.StaffRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
@CrossOrigin(origins = "*")
public class UserController {

    private final UserRepository userRepository;
    private final StaffRepository staffRepository;
    private final PatientRepository patientRepository;
    private final DepartmentRepository departmentRepository;

    public UserController(UserRepository userRepository,
                          StaffRepository staffRepository,
                          PatientRepository patientRepository,
                          DepartmentRepository departmentRepository) {
        this.userRepository = userRepository;
        this.staffRepository = staffRepository;
        this.patientRepository = patientRepository;
        this.departmentRepository = departmentRepository;
    }

    @GetMapping("/staff")
    public ResponseEntity<List<User>> getStaffUsers() {
        List<User> staff = userRepository.findAll().stream()
                .filter(u -> u.getRole() != User.Role.PATIENT)
                .collect(Collectors.toList());
        return ResponseEntity.ok(staff);
    }

    @GetMapping("/profile")
    public ResponseEntity<UserProfileDTO> getCurrentUserProfile(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User authentication required");
        }

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User profile not found"));

        return ResponseEntity.ok(mapToProfileDTO(user));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserProfileDTO> updateCurrentUserProfile(
            @RequestBody UserProfileDTO dto,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User authentication required");
        }

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        // Update User core fields
        if (dto.getFirstName() != null && !dto.getFirstName().trim().isEmpty()) {
            user.setFirstName(dto.getFirstName().trim());
        }
        if (dto.getLastName() != null && !dto.getLastName().trim().isEmpty()) {
            user.setLastName(dto.getLastName().trim());
        }
        if (dto.getPhone() != null) {
            user.setPhone(dto.getPhone().trim());
        }

        User savedUser = userRepository.save(user);

        if (savedUser.getRole() == User.Role.PATIENT) {
            Optional<Patient> patientOpt = patientRepository.findById(savedUser.getUserId());
            Patient p = patientOpt.orElseGet(() -> {
                Patient newP = new Patient();
                newP.setUser(savedUser);
                newP.setPatientId(savedUser.getUserId());
                newP.setMedicalRefNo(String.format("PAT%03d", savedUser.getUserId()));
                return newP;
            });

            if (dto.getDateOfBirth() != null) p.setDateOfBirth(dto.getDateOfBirth());
            if (dto.getGender() != null) p.setGender(dto.getGender());
            if (dto.getStreet() != null) p.setStreet(dto.getStreet());
            if (dto.getAddress() != null) p.setStreet(dto.getAddress());
            if (dto.getCity() != null) p.setCity(dto.getCity());
            if (dto.getState() != null) p.setState(dto.getState());
            if (dto.getPostalCode() != null) p.setPostalCode(dto.getPostalCode());
            if (dto.getContactName() != null) p.setContactName(dto.getContactName());
            if (dto.getContactPhone() != null) p.setContactPhone(dto.getContactPhone());

            // MedicalRefNo is locked and unchangeable
            patientRepository.save(p);
        } else {
            Optional<Staff> staffOpt = staffRepository.findById(savedUser.getUserId());
            Staff s = staffOpt.orElseGet(() -> {
                Staff newS = new Staff();
                newS.setUser(savedUser);
                newS.setStaffId(savedUser.getUserId());
                newS.setStaffRefNo(String.format("STF%03d", savedUser.getUserId()));
                return newS;
            });

            if (dto.getJobPosition() != null) s.setJobPosition(dto.getJobPosition());
            if (dto.getGender() != null) s.setGender(dto.getGender());
            if (dto.getAddress() != null) s.setAddress(dto.getAddress());

            // Note: Staff ID, Staff Ref No, and Department are explicitly locked/unchangeable.
            staffRepository.save(s);
        }

        return ResponseEntity.ok(mapToProfileDTO(savedUser));
    }

    // Admin / Management endpoints for Patients & Staff CRUD
    @GetMapping("/patients")
    public ResponseEntity<List<UserProfileDTO>> getAllPatients() {
        List<User> patients = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.PATIENT)
                .collect(Collectors.toList());
        List<UserProfileDTO> dtos = patients.stream().map(this::mapToProfileDTO).collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @PutMapping("/patients/{id}")
    public ResponseEntity<UserProfileDTO> updatePatient(
            @PathVariable Integer id,
            @RequestBody UserProfileDTO dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));

        if (dto.getFirstName() != null) user.setFirstName(dto.getFirstName().trim());
        if (dto.getLastName() != null) user.setLastName(dto.getLastName().trim());
        if (dto.getPhone() != null) user.setPhone(dto.getPhone().trim());

        User savedUser = userRepository.save(user);

        Patient p = patientRepository.findById(id).orElseGet(() -> {
            Patient newP = new Patient();
            newP.setUser(savedUser);
            newP.setPatientId(savedUser.getUserId());
            newP.setMedicalRefNo(String.format("PAT%03d", savedUser.getUserId()));
            return newP;
        });

        if (dto.getGender() != null) p.setGender(dto.getGender());
        if (dto.getAddress() != null) p.setStreet(dto.getAddress());
        if (dto.getContactName() != null) p.setContactName(dto.getContactName());

        patientRepository.save(p);
        return ResponseEntity.ok(mapToProfileDTO(savedUser));
    }

    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;

    @DeleteMapping("/patients/{id}")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, String>> deletePatient(@PathVariable Integer id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found"));

        // 1. Delete Appointment payment slips on disk & delete Appointments
        List<String> paymentSlips = entityManager.createQuery(
                "SELECT a.paymentSlip FROM Appointment a WHERE a.patient.patientId = :pid AND a.paymentSlip IS NOT NULL", String.class)
                .setParameter("pid", id)
                .getResultList();
        for (String slip : paymentSlips) {
            deleteDiskFileSafely(slip, "payments");
        }
        entityManager.createQuery("DELETE FROM Appointment a WHERE a.patient.patientId = :pid")
                .setParameter("pid", id)
                .executeUpdate();

        // 2. Delete Conversations and Messages linked to this patient
        List<Integer> convIds = entityManager.createQuery("SELECT c.conversationId FROM Conversation c WHERE c.patient.patientId = :pid", Integer.class)
                .setParameter("pid", id)
                .getResultList();
        if (!convIds.isEmpty()) {
            entityManager.createQuery("DELETE FROM Message m WHERE m.conversation.conversationId IN :cids")
                    .setParameter("cids", convIds)
                    .executeUpdate();
            entityManager.createQuery("DELETE FROM Conversation c WHERE c.conversationId IN :cids")
                    .setParameter("cids", convIds)
                    .executeUpdate();
        }

        // 3. Delete Satisfaction Feedback
        entityManager.createQuery("DELETE FROM SatisfactionFeedback sf WHERE sf.patient.patientId = :pid")
                .setParameter("pid", id)
                .executeUpdate();

        // 4. Delete Feedback and Feedback Comments
        entityManager.createQuery("DELETE FROM FeedbackComment fc WHERE fc.author.userId = :pid")
                .setParameter("pid", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM FeedbackComment fc WHERE fc.feedback.patient.patientId = :pid")
                .setParameter("pid", id)
                .executeUpdate();
        entityManager.createQuery("DELETE FROM Feedback f WHERE f.patient.patientId = :pid")
                .setParameter("pid", id)
                .executeUpdate();

        // 5. Delete Patient Reports & physical files on disk
        List<String> reportFiles = entityManager.createQuery(
                "SELECT pr.storedFileName FROM PatientReport pr WHERE pr.patient.userId = :pid AND pr.storedFileName IS NOT NULL", String.class)
                .setParameter("pid", id)
                .getResultList();
        for (String rf : reportFiles) {
            deleteDiskFileSafely(rf, "reports");
        }
        entityManager.createQuery("DELETE FROM PatientReport pr WHERE pr.patient.userId = :pid")
                .setParameter("pid", id)
                .executeUpdate();

        // 6. Delete Tickets and their updates/attachments/notes/disk files
        List<Integer> ticketIds = entityManager.createQuery("SELECT t.ticketId FROM Ticket t WHERE t.patient.patientId = :pid", Integer.class)
                .setParameter("pid", id)
                .getResultList();
        if (!ticketIds.isEmpty()) {
            entityManager.createQuery("UPDATE Appointment a SET a.linkedTicket = null WHERE a.linkedTicket.ticketId IN :tids")
                    .setParameter("tids", ticketIds)
                    .executeUpdate();
            entityManager.createQuery("UPDATE Conversation c SET c.linkedTicket = null WHERE c.linkedTicket.ticketId IN :tids")
                    .setParameter("tids", ticketIds)
                    .executeUpdate();
            entityManager.createQuery("DELETE FROM TicketUpdate tu WHERE tu.ticket.ticketId IN :tids")
                    .setParameter("tids", ticketIds)
                    .executeUpdate();

            List<String> attachPaths = entityManager.createQuery(
                    "SELECT ta.fileName FROM TicketAttachment ta WHERE ta.ticket.ticketId IN :tids AND ta.fileName IS NOT NULL", String.class)
                    .setParameter("tids", ticketIds)
                    .getResultList();
            for (String ap : attachPaths) {
                deleteDiskFileSafely(ap, "attachments");
            }
            entityManager.createQuery("DELETE FROM TicketAttachment ta WHERE ta.ticket.ticketId IN :tids")
                    .setParameter("tids", ticketIds)
                    .executeUpdate();

            entityManager.createQuery("DELETE FROM InternalNote n WHERE n.ticket.ticketId IN :tids")
                    .setParameter("tids", ticketIds)
                    .executeUpdate();
            entityManager.createQuery("DELETE FROM SatisfactionFeedback sf WHERE sf.ticket.ticketId IN :tids")
                    .setParameter("tids", ticketIds)
                    .executeUpdate();
            entityManager.createQuery("DELETE FROM Ticket t WHERE t.ticketId IN :tids")
                    .setParameter("tids", ticketIds)
                    .executeUpdate();
        }

        // 7. Delete mirrored ServiceRequest records
        entityManager.createQuery("DELETE FROM ServiceRequest sr WHERE sr.patient.patientId = :pid")
                .setParameter("pid", id)
                .executeUpdate();

        // 8. Delete Notifications
        entityManager.createQuery("DELETE FROM Notification n WHERE n.recipient.userId = :uid")
                .setParameter("uid", id)
                .executeUpdate();

        // 9. Delete Patient entity and User entity
        patientRepository.findById(id).ifPresent(patientRepository::delete);
        entityManager.flush();
        userRepository.delete(user);
        entityManager.flush();

        Map<String, String> res = new HashMap<>();
        res.put("message", "Patient #" + id + " deleted successfully.");
        return ResponseEntity.ok(res);
    }

    @GetMapping("/staff-list")
    public ResponseEntity<List<UserProfileDTO>> getAllStaffProfiles() {
        List<User> staffUsers = userRepository.findAll().stream()
                .filter(u -> u.getRole() != User.Role.PATIENT)
                .collect(Collectors.toList());
        List<UserProfileDTO> dtos = staffUsers.stream().map(this::mapToProfileDTO).collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @PutMapping("/staff/{id}")
    public ResponseEntity<UserProfileDTO> updateStaff(
            @PathVariable Integer id,
            @RequestBody UserProfileDTO dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff not found"));

        if (dto.getFirstName() != null) user.setFirstName(dto.getFirstName().trim());
        if (dto.getLastName() != null) user.setLastName(dto.getLastName().trim());
        if (dto.getPhone() != null) user.setPhone(dto.getPhone().trim());

        User savedUser = userRepository.save(user);

        Staff s = staffRepository.findById(id).orElseGet(() -> {
            Staff newS = new Staff();
            newS.setUser(savedUser);
            newS.setStaffId(savedUser.getUserId());
            newS.setStaffRefNo(String.format("STF%03d", savedUser.getUserId()));
            return newS;
        });

        if (dto.getJobPosition() != null) s.setJobPosition(dto.getJobPosition());
        if (dto.getGender() != null) s.setGender(dto.getGender());
        if (dto.getAddress() != null) s.setAddress(dto.getAddress());

        // Note: Staff ID, Staff Ref No, and Department remain locked/unchangeable.
        staffRepository.save(s);
        return ResponseEntity.ok(mapToProfileDTO(savedUser));
    }

    @DeleteMapping("/staff/{id}")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, String>> deleteStaff(@PathVariable Integer id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff member not found"));

        User admin = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.ADMIN && !u.getUserId().equals(id))
                .findFirst().orElse(null);

        // 1. Unassign tickets assigned to this staff member
        entityManager.createQuery("UPDATE Ticket t SET t.assignedStaff = null WHERE t.assignedStaff.userId = :uid")
                .setParameter("uid", id)
                .executeUpdate();

        // 2. Unassign conversations assigned to this staff member
        entityManager.createQuery("UPDATE Conversation c SET c.assignedStaff = null WHERE c.assignedStaff.userId = :uid")
                .setParameter("uid", id)
                .executeUpdate();

        // 3. If doctor record exists for this staff member, handle doctor and availabilities
        List<Integer> docIds = entityManager.createQuery("SELECT d.doctorId FROM Doctor d WHERE d.user.userId = :uid", Integer.class)
                .setParameter("uid", id)
                .getResultList();
        if (!docIds.isEmpty()) {
            List<String> docPaymentSlips = entityManager.createQuery(
                    "SELECT a.paymentSlip FROM Appointment a WHERE a.doctor.doctorId IN :dids AND a.paymentSlip IS NOT NULL", String.class)
                    .setParameter("dids", docIds)
                    .getResultList();
            for (String slip : docPaymentSlips) {
                deleteDiskFileSafely(slip, "payments");
            }
            entityManager.createQuery("DELETE FROM DoctorAvailability da WHERE da.doctor.doctorId IN :dids")
                    .setParameter("dids", docIds)
                    .executeUpdate();
            entityManager.createQuery("DELETE FROM Appointment a WHERE a.doctor.doctorId IN :dids")
                    .setParameter("dids", docIds)
                    .executeUpdate();
            entityManager.createQuery("DELETE FROM Doctor d WHERE d.doctorId IN :dids")
                    .setParameter("dids", docIds)
                    .executeUpdate();
        }

        // 4. Nullify TicketUpdate and InternalNote references
        entityManager.createQuery("UPDATE TicketUpdate tu SET tu.user = null WHERE tu.user.userId = :uid")
                .setParameter("uid", id)
                .executeUpdate();
        entityManager.createQuery("UPDATE InternalNote n SET n.author = null WHERE n.author.userId = :uid")
                .setParameter("uid", id)
                .executeUpdate();

        // 5. Reassign messages sent by staff to admin
        if (admin != null) {
            entityManager.createQuery("UPDATE Message m SET m.sender = :admin WHERE m.sender.userId = :uid")
                    .setParameter("admin", admin)
                    .setParameter("uid", id)
                    .executeUpdate();
            entityManager.createQuery("UPDATE PatientReport pr SET pr.createdBy = :admin WHERE pr.createdBy.userId = :uid")
                    .setParameter("admin", admin)
                    .setParameter("uid", id)
                    .executeUpdate();
            entityManager.createQuery("UPDATE KnowledgeArticle ka SET ka.author = :admin WHERE ka.author.userId = :uid")
                    .setParameter("admin", admin)
                    .setParameter("uid", id)
                    .executeUpdate();
            entityManager.createQuery("UPDATE KnowledgeDocument kd SET kd.uploadedBy = :admin WHERE kd.uploadedBy.userId = :uid")
                    .setParameter("admin", admin)
                    .setParameter("uid", id)
                    .executeUpdate();
        } else {
            entityManager.createQuery("UPDATE PatientReport pr SET pr.createdBy = null WHERE pr.createdBy.userId = :uid")
                    .setParameter("uid", id)
                    .executeUpdate();
            entityManager.createQuery("UPDATE KnowledgeArticle ka SET ka.author = null WHERE ka.author.userId = :uid")
                    .setParameter("uid", id)
                    .executeUpdate();
            entityManager.createQuery("UPDATE KnowledgeDocument kd SET kd.uploadedBy = null WHERE kd.uploadedBy.userId = :uid")
                    .setParameter("uid", id)
                    .executeUpdate();
        }

        // 6. Delete feedback comments authored by this staff
        entityManager.createQuery("DELETE FROM FeedbackComment fc WHERE fc.author.userId = :uid")
                .setParameter("uid", id)
                .executeUpdate();

        // 7. Delete Notifications
        entityManager.createQuery("DELETE FROM Notification n WHERE n.recipient.userId = :uid")
                .setParameter("uid", id)
                .executeUpdate();

        // 7. Delete Patient Reports created by this staff member? Reassign to admin or delete if no admin
        // (Already handled above for createdBy; also ensure no stray FeedbackComments or Notifications)
        // 8. Also clean up any PatientReport where user was referenced as patient
        List<String> staffOwnReportFiles = entityManager.createQuery(
                "SELECT pr.storedFileName FROM PatientReport pr WHERE pr.patient.userId = :uid AND pr.storedFileName IS NOT NULL", String.class)
                .setParameter("uid", id)
                .getResultList();
        for (String rf : staffOwnReportFiles) {
            deleteDiskFileSafely(rf, "reports");
        }
        entityManager.createQuery("DELETE FROM PatientReport pr WHERE pr.patient.userId = :uid")
                .setParameter("uid", id)
                .executeUpdate();

        // 9. Delete Staff entity and User entity
        staffRepository.findById(id).ifPresent(staffRepository::delete);
        entityManager.flush();
        userRepository.delete(user);
        entityManager.flush();

        Map<String, String> res = new HashMap<>();
        res.put("message", "Staff #" + id + " deleted successfully.");
        return ResponseEntity.ok(res);
    }

    private void deleteDiskFileSafely(String filePath, String subDir) {
        if (filePath == null || filePath.trim().isEmpty()) return;
        try {
            java.nio.file.Path baseDir = java.nio.file.Paths.get("uploads", subDir).toAbsolutePath().normalize();
            java.nio.file.Path targetPath;
            if (filePath.startsWith("/") || filePath.startsWith("\\")) {
                targetPath = java.nio.file.Paths.get(filePath.substring(1)).toAbsolutePath().normalize();
            } else {
                targetPath = java.nio.file.Paths.get(filePath).toAbsolutePath().normalize();
            }
            if (!targetPath.startsWith(baseDir)) {
                targetPath = baseDir.resolve(java.nio.file.Paths.get(filePath).getFileName()).normalize();
            }
            if (targetPath.startsWith(baseDir)) {
                java.nio.file.Files.deleteIfExists(targetPath);
            }
        } catch (Exception ignored) {
        }
    }

    private UserProfileDTO mapToProfileDTO(User user) {
        UserProfileDTO dto = new UserProfileDTO();
        dto.setUserId(user.getUserId());
        dto.setFirstName(user.getFirstName());
        dto.setLastName(user.getLastName());
        dto.setEmail(user.getEmail());
        dto.setPhone(user.getPhone());
        dto.setRole(user.getRole() != null ? user.getRole().name() : "PATIENT");
        dto.setStatus(user.getStatus() != null ? user.getStatus().name() : "ACTIVE");

        if (user.getRole() == User.Role.PATIENT) {
            Optional<Patient> pOpt = patientRepository.findById(user.getUserId());
            if (pOpt.isPresent()) {
                Patient p = pOpt.get();
                dto.setPatientId(p.getPatientId());
                dto.setMedicalRefNo(p.getMedicalRefNo() != null ? p.getMedicalRefNo() : String.format("PAT%03d", p.getPatientId()));
                dto.setDateOfBirth(p.getDateOfBirth());
                dto.setGender(p.getGender());
                dto.setStreet(p.getStreet());
                dto.setCity(p.getCity());
                dto.setState(p.getState());
                dto.setPostalCode(p.getPostalCode());
                dto.setAddress(p.getStreet() != null ? p.getStreet() : "");
                dto.setContactName(p.getContactName());
                dto.setContactPhone(p.getContactPhone());
            } else {
                dto.setPatientId(user.getUserId());
                dto.setMedicalRefNo(String.format("PAT%03d", user.getUserId()));
            }
        } else {
            Optional<Staff> sOpt = staffRepository.findById(user.getUserId());
            if (sOpt.isPresent()) {
                Staff s = sOpt.get();
                dto.setStaffId(s.getStaffId());
                dto.setStaffRefNo(s.getStaffRefNo() != null ? s.getStaffRefNo() : String.format("STF%03d", s.getStaffId()));
                if (s.getDepartment() != null) {
                    dto.setDepartmentId(s.getDepartment().getDepartmentId());
                    dto.setDepartmentName(s.getDepartment().getName());
                } else {
                    dto.setDepartmentName("General Clinical Support");
                }
                dto.setJobPosition(s.getJobPosition() != null ? s.getJobPosition() : "Staff Member");
                dto.setGender(s.getGender());
                dto.setAddress(s.getAddress());
            } else {
                dto.setStaffId(user.getUserId());
                dto.setStaffRefNo(String.format("STF%03d", user.getUserId()));
                dto.setDepartmentName("General Support");
                dto.setJobPosition("Staff Member");
            }
        }

        return dto;
    }
}
