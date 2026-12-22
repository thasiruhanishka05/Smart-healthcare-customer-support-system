package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.dto.AuthResponse;
import com.example.Customer_Support_System.dto.LoginRequest;
import com.example.Customer_Support_System.dto.PatientSignupRequest;
import com.example.Customer_Support_System.dto.StaffSignupRequest;
import com.example.Customer_Support_System.entity.Department;
import com.example.Customer_Support_System.entity.Patient;
import com.example.Customer_Support_System.entity.Staff;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.DepartmentRepository;
import com.example.Customer_Support_System.repository.PatientRepository;
import com.example.Customer_Support_System.repository.StaffRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import com.example.Customer_Support_System.service.EmailNotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class AuthController {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final StaffRepository staffRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailNotificationService emailNotificationService;

    public AuthController(UserRepository userRepository,
                          PatientRepository patientRepository,
                          StaffRepository staffRepository,
                          DepartmentRepository departmentRepository,
                          PasswordEncoder passwordEncoder,
                          EmailNotificationService emailNotificationService) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.staffRepository = staffRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailNotificationService = emailNotificationService;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request) {
        if (request == null || request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        if (request.getPassword() == null || request.getPassword().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password is required");
        }

        String email = request.getEmail().trim();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));

        // Verify password strictly against the stored BCrypt hash
        String storedHash = user.getPasswordHash();
        boolean passwordMatches = storedHash != null && passwordEncoder.matches(request.getPassword(), storedHash);

        if (!passwordMatches) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }

        // Enforce staff approval workflow status on backend before allowing login
        if (user.getRole() != User.Role.PATIENT && user.getRole() != User.Role.ADMIN) {
            enforceStaffApproval(user);
        }

        if (user.getStatus() != User.Status.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is suspended or inactive");
        }

        Integer patientId = null;
        Integer staffId = null;
        String staffRefNo = null;
        String departmentName = null;
        String jobPosition = null;

        if (user.getRole() == User.Role.PATIENT) {
            Optional<Patient> patientOpt = patientRepository.findById(user.getUserId());
            patientId = patientOpt.map(Patient::getPatientId).orElse(user.getUserId());
        } else {
            Optional<Staff> staffOpt = staffRepository.findById(user.getUserId());
            if (staffOpt.isPresent()) {
                Staff s = staffOpt.get();
                staffId = s.getStaffId();
                staffRefNo = s.getStaffRefNo();
                departmentName = (s.getDepartment() != null) ? s.getDepartment().getName() : "General Support";
                jobPosition = s.getJobPosition();
            } else {
                staffId = user.getUserId();
                staffRefNo = String.format("STF%03d", user.getUserId());
                departmentName = user.getRole() == User.Role.ADMIN ? "Admin / Global" : "Clinical Support";
                jobPosition = "Staff Member";
            }
        }

        String token = UUID.randomUUID().toString();

        AuthResponse response = new AuthResponse(
                user.getUserId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole().name(),
                patientId,
                staffId,
                staffRefNo,
                departmentName,
                jobPosition,
                token,
                "Login successful"
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/signup-patient")
    public ResponseEntity<AuthResponse> signupPatient(@RequestBody PatientSignupRequest request) {
        if (request == null || request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        if (request.getPassword() == null || request.getPassword().trim().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters");
        }
        if (userRepository.findByEmail(request.getEmail().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
        }

        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(User.Role.PATIENT);
        user.setStatus(User.Status.ACTIVE);
        user.setCreatedAt(LocalDateTime.now());
        
        user = userRepository.save(user);

        Patient patient = new Patient();
        patient.setUser(user);
        patient.setPatientId(user.getUserId());
        patient.setMedicalRefNo(String.format("PAT%03d", user.getUserId()));
        if (request.getDateOfBirth() != null && !request.getDateOfBirth().isEmpty()) {
            patient.setDateOfBirth(LocalDate.parse(request.getDateOfBirth()));
        }
        patient.setGender(request.getGender());
        patient.setStreet(request.getAddress()); // mapping address to street for now
        patient.setContactName(request.getEmergencyContact());
        patient.setNewRecord(true);
        patient = patientRepository.save(patient);

        String token = UUID.randomUUID().toString();

        AuthResponse response = new AuthResponse(
                user.getUserId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole().name(),
                patient.getPatientId(),
                null,
                null,
                null,
                null,
                token,
                "Signup successful"
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/signup-staff")
    public ResponseEntity<Map<String, Object>> signupStaff(@RequestBody StaffSignupRequest request) {
        if (request == null || request.getEmail() == null || request.getEmail().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }
        if (request.getPassword() == null || request.getPassword().trim().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at least 8 characters");
        }
        if (userRepository.findByEmail(request.getEmail().trim()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already in use");
        }
        Department dept = null;
        if (request.getDepartmentId() != null) {
            dept = departmentRepository.findById(request.getDepartmentId()).orElse(null);
        }

        LocalDateTime registeredAt = LocalDateTime.now();

        User user = new User();
        user.setFirstName(request.getFirstName());
        user.setLastName(request.getLastName());
        user.setEmail(request.getEmail().trim());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(User.Role.DEPARTMENT_STAFF);
        // Keep account inactive until Administrator approves registration
        user.setStatus(User.Status.SUSPENDED);
        user.setCreatedAt(registeredAt);

        user = userRepository.save(user);

        Staff staff = new Staff();
        staff.setUser(user);
        staff.setStaffId(user.getUserId());
        staff.setStaffRefNo(String.format("STF%03d", user.getUserId()));
        staff.setDepartment(dept);
        staff.setJobPosition(request.getJobPosition());
        staff.setGender(request.getGender());
        staff.setAddress(request.getAddress());
        staff.setApprovalStatus(Staff.ApprovalStatus.PENDING);
        staff.setNewRecord(true);
        staff = staffRepository.save(staff);

        String fullName = ((user.getFirstName() != null ? user.getFirstName() : "") + " " +
                (user.getLastName() != null ? user.getLastName() : "")).trim();

        EmailNotificationService.EmailResult emailResult = emailNotificationService.sendNewStaffRegistrationAdminAlert(
                fullName,
                user.getEmail(),
                staff.getJobPosition(),
                registeredAt
        );

        Map<String, Object> response = new HashMap<>();
        response.put("staffId", staff.getStaffId());
        response.put("staffRefNo", staff.getStaffRefNo());
        response.put("email", user.getEmail());
        response.put("approvalStatus", Staff.ApprovalStatus.PENDING.name());
        response.put("adminEmailSent", emailResult.sent());
        response.put("adminEmailStatusMessage", emailResult.message());
        response.put("message", "Your registration has been submitted successfully. Your account is currently waiting for Admin approval. You will receive an email notification once your account has been approved.");

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, String>> logout() {
        Map<String, String> body = new HashMap<>();
        body.put("message", "Logged out successfully");
        return ResponseEntity.ok(body);
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> getCurrentUser(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not authenticated");
        }

        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (user.getRole() != User.Role.PATIENT && user.getRole() != User.Role.ADMIN) {
            enforceStaffApproval(user);
        }
        if (user.getStatus() != User.Status.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your account is suspended or inactive");
        }

        Integer patientId = null;
        Integer staffId = null;
        String staffRefNo = null;
        String departmentName = null;
        String jobPosition = null;

        if (user.getRole() == User.Role.PATIENT) {
            Optional<Patient> patientOpt = patientRepository.findById(user.getUserId());
            patientId = patientOpt.map(Patient::getPatientId).orElse(user.getUserId());
        } else {
            Optional<Staff> staffOpt = staffRepository.findById(user.getUserId());
            if (staffOpt.isPresent()) {
                Staff s = staffOpt.get();
                staffId = s.getStaffId();
                staffRefNo = s.getStaffRefNo();
                departmentName = (s.getDepartment() != null) ? s.getDepartment().getName() : "General Support";
                jobPosition = s.getJobPosition();
            } else {
                staffId = user.getUserId();
                staffRefNo = String.format("STF%03d", user.getUserId());
                departmentName = user.getRole() == User.Role.ADMIN ? "Admin / Global" : "Clinical Support";
                jobPosition = "Staff Member";
            }
        }

        AuthResponse response = new AuthResponse(
                user.getUserId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getRole().name(),
                patientId,
                staffId,
                staffRefNo,
                departmentName,
                jobPosition,
                "active-session",
                "User profile retrieved"
        );

        return ResponseEntity.ok(response);
    }

    private void enforceStaffApproval(User user) {
        Optional<Staff> staffOpt = staffRepository.findById(user.getUserId());
        if (staffOpt.isPresent() && staffOpt.get().getApprovalStatus() != null) {
            Staff.ApprovalStatus approvalStatus = staffOpt.get().getApprovalStatus();
            if (approvalStatus == Staff.ApprovalStatus.PENDING) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Your account is waiting for Admin approval. Please wait until the Admin approves your registration."
                );
            }
            if (approvalStatus == Staff.ApprovalStatus.REJECTED) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Your registration request has been rejected. Please contact the Administrator for further information."
                );
            }
            if (approvalStatus == Staff.ApprovalStatus.SUSPENDED) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Your account is suspended or inactive. Please contact the Administrator."
                );
            }
        }
    }
}
