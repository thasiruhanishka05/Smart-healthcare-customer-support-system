package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.entity.Staff;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.StaffRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import com.example.Customer_Support_System.service.EmailNotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/staff-approvals")
@CrossOrigin(origins = "*")
public class StaffApprovalController {

    private final StaffRepository staffRepository;
    private final UserRepository userRepository;
    private final EmailNotificationService emailNotificationService;

    public StaffApprovalController(StaffRepository staffRepository,
                                   UserRepository userRepository,
                                   EmailNotificationService emailNotificationService) {
        this.staffRepository = staffRepository;
        this.userRepository = userRepository;
        this.emailNotificationService = emailNotificationService;
    }

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Long>> getSummary(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdmin(currentUserId);

        List<Staff> allStaff = staffRepository.findAll();
        long pending = 0;
        long approved = 0;
        long rejected = 0;
        long suspended = 0;

        for (Staff s : allStaff) {
            Staff.ApprovalStatus st = resolveEffectiveStatus(s);
            switch (st) {
                case PENDING -> pending++;
                case APPROVED -> approved++;
                case REJECTED -> rejected++;
                case SUSPENDED -> suspended++;
            }
        }

        Map<String, Long> result = new LinkedHashMap<>();
        result.put("pendingCount", pending);
        result.put("approvedCount", approved);
        result.put("rejectedCount", rejected);
        result.put("suspendedCount", suspended);
        result.put("totalCount", (long) allStaff.size());
        return ResponseEntity.ok(result);
    }

    @GetMapping
    public ResponseEntity<List<Map<String, Object>>> listStaffRequests(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search) {
        requireAdmin(currentUserId);

        List<Staff> allStaff = staffRepository.findAll();
        String statusFilter = status != null ? status.trim().toUpperCase() : "";
        String query = search != null ? search.trim().toLowerCase() : "";

        List<Map<String, Object>> rows = allStaff.stream()
                .filter(s -> s.getUser() != null && s.getUser().getRole() != User.Role.PATIENT)
                .filter(s -> {
                    if (statusFilter.isEmpty() || "ALL".equals(statusFilter)) return true;
                    return resolveEffectiveStatus(s).name().equals(statusFilter);
                })
                .filter(s -> {
                    if (query.isEmpty()) return true;
                    String fullName = ((s.getUser().getFirstName() != null ? s.getUser().getFirstName() : "") + " " +
                            (s.getUser().getLastName() != null ? s.getUser().getLastName() : "")).toLowerCase();
                    String email = s.getUser().getEmail() != null ? s.getUser().getEmail().toLowerCase() : "";
                    String pos = s.getJobPosition() != null ? s.getJobPosition().toLowerCase() : "";
                    return fullName.contains(query) || email.contains(query) || pos.contains(query);
                })
                .sorted(Comparator.comparing((Staff s) -> resolveEffectiveStatus(s) == Staff.ApprovalStatus.PENDING ? 0 : 1)
                        .thenComparing(s -> s.getUser().getCreatedAt() != null ? s.getUser().getCreatedAt() : LocalDateTime.MIN, Comparator.reverseOrder()))
                .map(this::mapToDto)
                .collect(Collectors.toList());

        return ResponseEntity.ok(rows);
    }

    @GetMapping("/{staffId}")
    public ResponseEntity<Map<String, Object>> getStaffDetail(
            @PathVariable Integer staffId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdmin(currentUserId);

        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff registration request not found"));
        return ResponseEntity.ok(mapToDto(staff));
    }

    @PostMapping("/{staffId}/approve")
    @Transactional
    public ResponseEntity<Map<String, Object>> approveStaff(
            @PathVariable Integer staffId,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        User admin = requireAdmin(currentUserId);

        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff registration request not found"));

        if (staff.getUser() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Linked user account not found");
        }
        if (staff.getUser().getUserId().equals(admin.getUserId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrators cannot approve their own account");
        }

        staff.setApprovalStatus(Staff.ApprovalStatus.APPROVED);
        staff.setRejectionReason(null);
        staff.setReviewedByAdminId(admin.getUserId());
        staff.setReviewedAt(LocalDateTime.now());
        staffRepository.save(staff);

        User user = staff.getUser();
        user.setStatus(User.Status.ACTIVE);
        userRepository.save(user);

        String staffName = (user.getFirstName() + " " + user.getLastName()).trim();
        EmailNotificationService.EmailResult emailResult = emailNotificationService.sendStaffApprovalEmail(user.getEmail(), staffName);

        Map<String, Object> response = mapToDto(staff);
        response.put("message", "Staff registration approved and account activated.");
        response.put("emailSent", emailResult.sent());
        response.put("emailStatusMessage", emailResult.message());
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{staffId}/reject")
    @Transactional
    public ResponseEntity<Map<String, Object>> rejectStaff(
            @PathVariable Integer staffId,
            @RequestBody(required = false) Map<String, String> payload,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        User admin = requireAdmin(currentUserId);

        Staff staff = staffRepository.findById(staffId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Staff registration request not found"));

        if (staff.getUser() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Linked user account not found");
        }
        if (staff.getUser().getUserId().equals(admin.getUserId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Administrators cannot reject their own account");
        }

        String reason = (payload != null && payload.get("reason") != null) ? payload.get("reason").trim() : null;

        staff.setApprovalStatus(Staff.ApprovalStatus.REJECTED);
        staff.setRejectionReason(reason != null && !reason.isEmpty() ? reason : null);
        staff.setReviewedByAdminId(admin.getUserId());
        staff.setReviewedAt(LocalDateTime.now());
        staffRepository.save(staff);

        User user = staff.getUser();
        user.setStatus(User.Status.SUSPENDED);
        userRepository.save(user);

        String staffName = (user.getFirstName() + " " + user.getLastName()).trim();
        EmailNotificationService.EmailResult emailResult = emailNotificationService.sendStaffRejectionEmail(user.getEmail(), staffName, reason);

        Map<String, Object> response = mapToDto(staff);
        response.put("message", "Staff registration rejected.");
        response.put("emailSent", emailResult.sent());
        response.put("emailStatusMessage", emailResult.message());
        return ResponseEntity.ok(response);
    }

    private User requireAdmin(Integer currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Admin authentication is required");
        }
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid administrator account"));
        if (user.getRole() != User.Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only Administrators can manage staff registration approvals");
        }
        return user;
    }

    private Staff.ApprovalStatus resolveEffectiveStatus(Staff s) {
        if (s.getApprovalStatus() != null) return s.getApprovalStatus();
        // Legacy records created before approval workflow existed default to APPROVED if ACTIVE
        if (s.getUser() != null && s.getUser().getStatus() == User.Status.SUSPENDED) {
            return Staff.ApprovalStatus.SUSPENDED;
        }
        return Staff.ApprovalStatus.APPROVED;
    }

    private Map<String, Object> mapToDto(Staff s) {
        User u = s.getUser();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("staffId", s.getStaffId());
        m.put("staffRefNo", s.getStaffRefNo() != null ? s.getStaffRefNo() : String.format("STF%03d", s.getStaffId()));
        m.put("firstName", u != null ? u.getFirstName() : "");
        m.put("lastName", u != null ? u.getLastName() : "");
        m.put("fullName", u != null ? (u.getFirstName() + " " + u.getLastName()).trim() : "");
        m.put("email", u != null ? u.getEmail() : "");
        m.put("phone", u != null ? u.getPhone() : "");
        m.put("role", u != null && u.getRole() != null ? u.getRole().name() : "");
        m.put("accountStatus", u != null && u.getStatus() != null ? u.getStatus().name() : "");
        m.put("jobPosition", s.getJobPosition() != null ? s.getJobPosition() : "Staff Member");
        m.put("departmentName", s.getDepartment() != null ? s.getDepartment().getName() : "Unassigned");
        m.put("gender", s.getGender() != null ? s.getGender() : "");
        m.put("address", s.getAddress() != null ? s.getAddress() : "");
        m.put("approvalStatus", resolveEffectiveStatus(s).name());
        m.put("rejectionReason", s.getRejectionReason());
        m.put("registrationDate", u != null ? u.getCreatedAt() : null);
        m.put("reviewedAt", s.getReviewedAt());
        m.put("reviewedByAdminId", s.getReviewedByAdminId());
        return m;
    }
}
