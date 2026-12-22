package com.example.Customer_Support_System;

import com.example.Customer_Support_System.controller.StaffApprovalController;
import com.example.Customer_Support_System.entity.Staff;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.StaffRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import com.example.Customer_Support_System.service.EmailNotificationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StaffApprovalControllerTest {

    private StaffRepository staffRepository;
    private UserRepository userRepository;
    private EmailNotificationService emailNotificationService;
    private StaffApprovalController controller;

    private User adminUser;
    private User pendingUser;
    private Staff pendingStaff;

    @BeforeEach
    void setUp() {
        staffRepository = Mockito.mock(StaffRepository.class);
        userRepository = Mockito.mock(UserRepository.class);
        emailNotificationService = Mockito.mock(EmailNotificationService.class);
        controller = new StaffApprovalController(staffRepository, userRepository, emailNotificationService);

        adminUser = new User();
        adminUser.setUserId(1);
        adminUser.setRole(User.Role.ADMIN);
        adminUser.setStatus(User.Status.ACTIVE);

        pendingUser = new User();
        pendingUser.setUserId(50);
        pendingUser.setFirstName("Kamal");
        pendingUser.setLastName("Silva");
        pendingUser.setEmail("kamal@smarthealth.com");
        pendingUser.setRole(User.Role.DEPARTMENT_STAFF);
        pendingUser.setStatus(User.Status.SUSPENDED);

        pendingStaff = new Staff();
        pendingStaff.setStaffId(50);
        pendingStaff.setUser(pendingUser);
        pendingStaff.setJobPosition("Nurse");
        pendingStaff.setApprovalStatus(Staff.ApprovalStatus.PENDING);
    }

    @Test
    void adminCanApprovePendingStaff() {
        when(userRepository.findById(1)).thenReturn(Optional.of(adminUser));
        when(staffRepository.findById(50)).thenReturn(Optional.of(pendingStaff));
        when(staffRepository.save(any(Staff.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(emailNotificationService.sendStaffApprovalEmail("kamal@smarthealth.com", "Kamal Silva"))
                .thenReturn(new EmailNotificationService.EmailResult(true, "Sent"));

        ResponseEntity<Map<String, Object>> res = controller.approveStaff(50, 1);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("APPROVED", res.getBody().get("approvalStatus"));
        assertEquals(User.Status.ACTIVE, pendingUser.getStatus());
        assertEquals(true, res.getBody().get("emailSent"));
    }

    @Test
    void adminCanRejectPendingStaff() {
        when(userRepository.findById(1)).thenReturn(Optional.of(adminUser));
        when(staffRepository.findById(50)).thenReturn(Optional.of(pendingStaff));
        when(staffRepository.save(any(Staff.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(emailNotificationService.sendStaffRejectionEmail("kamal@smarthealth.com", "Kamal Silva", "Incomplete credentials"))
                .thenReturn(new EmailNotificationService.EmailResult(true, "Sent"));

        ResponseEntity<Map<String, Object>> res = controller.rejectStaff(50, Map.of("reason", "Incomplete credentials"), 1);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertEquals("REJECTED", res.getBody().get("approvalStatus"));
        assertEquals(User.Status.SUSPENDED, pendingUser.getStatus());
        assertEquals("Incomplete credentials", res.getBody().get("rejectionReason"));
    }

    @Test
    void nonAdminCannotApproveStaff() {
        when(userRepository.findById(50)).thenReturn(Optional.of(pendingUser));
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> controller.approveStaff(50, 50));
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        verify(staffRepository, never()).save(any());
    }
}
