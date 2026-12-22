package com.example.Customer_Support_System;

import com.example.Customer_Support_System.controller.AuthController;
import com.example.Customer_Support_System.dto.AuthResponse;
import com.example.Customer_Support_System.dto.LoginRequest;
import com.example.Customer_Support_System.dto.StaffSignupRequest;
import com.example.Customer_Support_System.entity.Patient;
import com.example.Customer_Support_System.entity.Staff;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.DepartmentRepository;
import com.example.Customer_Support_System.repository.PatientRepository;
import com.example.Customer_Support_System.repository.StaffRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import com.example.Customer_Support_System.service.EmailNotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PatientRepository patientRepository;

    @Mock
    private StaffRepository staffRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailNotificationService emailNotificationService;

    @InjectMocks
    private AuthController authController;

    private User patientUser;
    private User staffUser;
    private Patient patient;
    private Staff approvedStaff;

    @BeforeEach
    void setUp() {
        patientUser = new User();
        patientUser.setUserId(2);
        patientUser.setFirstName("Sarah");
        patientUser.setLastName("Jenkins");
        patientUser.setEmail("sarah.jenkins@smarthealth.com");
        patientUser.setPasswordHash("$2a$10$encodedHash123");
        patientUser.setRole(User.Role.PATIENT);
        patientUser.setStatus(User.Status.ACTIVE);

        staffUser = new User();
        staffUser.setUserId(1);
        staffUser.setFirstName("Dr. J.");
        staffUser.setLastName("Smith");
        staffUser.setEmail("dr.smith@smarthealth.com");
        staffUser.setPasswordHash("$2a$10$encodedStaffHash");
        staffUser.setRole(User.Role.SUPPORT_OFFICER);
        staffUser.setStatus(User.Status.ACTIVE);

        approvedStaff = new Staff();
        approvedStaff.setStaffId(1);
        approvedStaff.setUser(staffUser);
        approvedStaff.setApprovalStatus(Staff.ApprovalStatus.APPROVED);

        patient = new Patient();
        patient.setPatientId(2);
        patient.setUser(patientUser);
    }

    @Test
    void testLogin_PatientSuccess() {
        LoginRequest req = new LoginRequest("sarah.jenkins@smarthealth.com", "password123");
        when(userRepository.findByEmail("sarah.jenkins@smarthealth.com")).thenReturn(Optional.of(patientUser));
        when(passwordEncoder.matches("password123", "$2a$10$encodedHash123")).thenReturn(true);
        when(patientRepository.findById(2)).thenReturn(Optional.of(patient));

        ResponseEntity<AuthResponse> response = authController.login(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("PATIENT", response.getBody().getRole());
        assertEquals(2, response.getBody().getUserId());
        assertEquals("Sarah", response.getBody().getFirstName());
    }

    @Test
    void testLogin_StaffApprovedSuccess() {
        LoginRequest req = new LoginRequest("dr.smith@smarthealth.com", "password123");
        when(userRepository.findByEmail("dr.smith@smarthealth.com")).thenReturn(Optional.of(staffUser));
        when(passwordEncoder.matches("password123", "$2a$10$encodedStaffHash")).thenReturn(true);
        when(staffRepository.findById(1)).thenReturn(Optional.of(approvedStaff));

        ResponseEntity<AuthResponse> response = authController.login(req);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("SUPPORT_OFFICER", response.getBody().getRole());
        assertEquals(1, response.getBody().getUserId());
    }

    @Test
    void testLogin_StaffPendingBlocked() {
        Staff pending = new Staff();
        pending.setStaffId(1);
        pending.setUser(staffUser);
        pending.setApprovalStatus(Staff.ApprovalStatus.PENDING);
        staffUser.setStatus(User.Status.SUSPENDED);

        LoginRequest req = new LoginRequest("dr.smith@smarthealth.com", "password123");
        when(userRepository.findByEmail("dr.smith@smarthealth.com")).thenReturn(Optional.of(staffUser));
        when(passwordEncoder.matches("password123", "$2a$10$encodedStaffHash")).thenReturn(true);
        when(staffRepository.findById(1)).thenReturn(Optional.of(pending));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> authController.login(req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertEquals("Your account is waiting for Admin approval. Please wait until the Admin approves your registration.", ex.getReason());
    }

    @Test
    void testLogin_StaffRejectedBlocked() {
        Staff rejected = new Staff();
        rejected.setStaffId(1);
        rejected.setUser(staffUser);
        rejected.setApprovalStatus(Staff.ApprovalStatus.REJECTED);
        staffUser.setStatus(User.Status.SUSPENDED);

        LoginRequest req = new LoginRequest("dr.smith@smarthealth.com", "password123");
        when(userRepository.findByEmail("dr.smith@smarthealth.com")).thenReturn(Optional.of(staffUser));
        when(passwordEncoder.matches("password123", "$2a$10$encodedStaffHash")).thenReturn(true);
        when(staffRepository.findById(1)).thenReturn(Optional.of(rejected));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> authController.login(req));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertEquals("Your registration request has been rejected. Please contact the Administrator for further information.", ex.getReason());
    }

    @Test
    void testSignupStaff_CreatesPendingAccountAndAlertsAdmin() {
        StaffSignupRequest req = new StaffSignupRequest();
        req.setFirstName("Nimal");
        req.setLastName("Perera");
        req.setEmail("nimal.staff@smarthealth.com");
        req.setPassword("SecurePass123!");
        req.setPhone("0771234567");
        req.setJobPosition("Support Officer");

        when(userRepository.findByEmail("nimal.staff@smarthealth.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("SecurePass123!")).thenReturn("$2a$10$encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setUserId(42);
            return u;
        });
        when(staffRepository.save(any(Staff.class))).thenAnswer(inv -> inv.getArgument(0));
        when(emailNotificationService.sendNewStaffRegistrationAdminAlert(any(), any(), any(), any()))
                .thenReturn(new EmailNotificationService.EmailResult(true, "Sent"));

        ResponseEntity<Map<String, Object>> res = authController.signupStaff(req);
        assertEquals(HttpStatus.CREATED, res.getStatusCode());
        assertEquals("PENDING", res.getBody().get("approvalStatus"));
        assertFalse(res.getBody().containsKey("token"));
        assertEquals("Your registration has been submitted successfully. Your account is currently waiting for Admin approval. You will receive an email notification once your account has been approved.",
                res.getBody().get("message"));
        verify(emailNotificationService).sendNewStaffRegistrationAdminAlert(eq("Nimal Perera"), eq("nimal.staff@smarthealth.com"), eq("Support Officer"), any());
    }

    @Test
    void testLogin_InvalidPassword() {
        LoginRequest req = new LoginRequest("sarah.jenkins@smarthealth.com", "wrongPassword");
        when(userRepository.findByEmail("sarah.jenkins@smarthealth.com")).thenReturn(Optional.of(patientUser));
        when(passwordEncoder.matches("wrongPassword", "$2a$10$encodedHash123")).thenReturn(false);

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> authController.login(req));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void testLogin_UserNotFound() {
        LoginRequest req = new LoginRequest("nonexistent@smarthealth.com", "password123");
        when(userRepository.findByEmail("nonexistent@smarthealth.com")).thenReturn(Optional.empty());

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> authController.login(req));
        assertEquals(HttpStatus.UNAUTHORIZED, ex.getStatusCode());
    }

    @Test
    void testLogout() {
        ResponseEntity<Map<String, String>> response = authController.logout();
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("Logged out successfully", response.getBody().get("message"));
    }
}
