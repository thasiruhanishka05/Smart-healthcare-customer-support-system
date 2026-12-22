package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.AppointmentRepository;
import com.example.Customer_Support_System.repository.TicketRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@RestController
@RequestMapping("/api/admin/analytics")
@CrossOrigin(origins = "*")
public class AdminAnalyticsController {

    private final TicketRepository ticketRepository;
    private final AppointmentRepository appointmentRepository;
    private final UserRepository userRepository;

    public AdminAnalyticsController(TicketRepository ticketRepository,
                                    AppointmentRepository appointmentRepository,
                                    UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.appointmentRepository = appointmentRepository;
        this.userRepository = userRepository;
    }

    private User requireAdmin(Integer currentUserId) {
        if (currentUserId == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User not found."));
        if (user.getRole() != User.Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied: Admin role required.");
        }
        return user;
    }

    /**
     * Aggregated summary of Service Requests using repository GROUP BY queries (Task 5).
     * Optional date range filter (fromDate, toDate). Admin only.
     */
    @GetMapping("/requests-summary")
    public ResponseEntity<Map<String, Object>> getRequestsSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdmin(currentUserId);

        boolean hasFilter = (fromDate != null && toDate != null);
        LocalDateTime startDT = hasFilter ? fromDate.atStartOfDay() : null;
        LocalDateTime endDT = hasFilter ? toDate.atTime(LocalTime.MAX) : null;

        List<Object[]> statusList = hasFilter
                ? ticketRepository.countByStatusGroupBetween(startDT, endDT)
                : ticketRepository.countByStatusGroup();

        List<Object[]> categoryList = hasFilter
                ? ticketRepository.countByCategoryGroupBetween(startDT, endDT)
                : ticketRepository.countByCategoryGroup();

        List<Object[]> deptList = hasFilter
                ? ticketRepository.countByDepartmentGroupBetween(startDT, endDT)
                : ticketRepository.countByDepartmentGroup();

        List<Object[]> overTimeList = hasFilter
                ? ticketRepository.countOverTimeGroupBetween(startDT, endDT)
                : ticketRepository.countOverTimeGroup();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        long total = 0, open = 0, resolved = 0, closed = 0, inProgress = 0;
        for (Object[] row : statusList) {
            String name = String.valueOf(row[0]);
            Long cnt = ((Number) row[1]).longValue();
            byStatus.put(name, cnt);
            total += cnt;
            String lower = name.toLowerCase();
            if (lower.contains("open") || lower.contains("pending") || lower.contains("new")) open += cnt;
            else if (lower.contains("progress")) inProgress += cnt;
            else if (lower.contains("resolv")) resolved += cnt;
            else if (lower.contains("close")) closed += cnt;
        }

        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (Object[] row : categoryList) {
            byCategory.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        Map<String, Long> byDepartment = new LinkedHashMap<>();
        for (Object[] row : deptList) {
            byDepartment.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        List<Map<String, Object>> overTime = new ArrayList<>();
        for (Object[] row : overTimeList) {
            Map<String, Object> point = new HashMap<>();
            point.put("date", String.valueOf(row[0]));
            point.put("count", ((Number) row[1]).longValue());
            overTime.add(point);
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("totalRequests", total);
        resp.put("openRequests", open);
        resp.put("inProgressRequests", inProgress);
        resp.put("resolvedRequests", resolved);
        resp.put("closedRequests", closed);
        resp.put("byStatus", byStatus);
        resp.put("byCategory", byCategory);
        resp.put("byDepartment", byDepartment);
        resp.put("overTime", overTime);
        resp.put("fromDate", fromDate != null ? fromDate.toString() : null);
        resp.put("toDate", toDate != null ? toDate.toString() : null);

        return ResponseEntity.ok(resp);
    }

    /**
     * Aggregated summary of Appointments using repository GROUP BY queries (Task 5).
     * Optional date range filter (fromDate, toDate). Admin only.
     */
    @GetMapping("/appointments-summary")
    public ResponseEntity<Map<String, Object>> getAppointmentsSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdmin(currentUserId);

        boolean hasFilter = (fromDate != null && toDate != null);

        List<Object[]> statusList = hasFilter
                ? appointmentRepository.countByStatusGroupBetween(fromDate, toDate)
                : appointmentRepository.countByStatusGroup();

        List<Object[]> deptList = hasFilter
                ? appointmentRepository.countByDepartmentGroupBetween(fromDate, toDate)
                : appointmentRepository.countByDepartmentGroup();

        List<Object[]> overTimeList = hasFilter
                ? appointmentRepository.countOverTimeGroupBetween(fromDate, toDate)
                : appointmentRepository.countOverTimeGroup();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        long total = 0, pending = 0, confirmed = 0, completed = 0, cancelled = 0;
        for (Object[] row : statusList) {
            String name = String.valueOf(row[0]);
            Long cnt = ((Number) row[1]).longValue();
            byStatus.put(name, cnt);
            total += cnt;
            String lower = name.toLowerCase();
            if (lower.contains("pending") || lower.contains("request")) pending += cnt;
            else if (lower.contains("confirm")) confirmed += cnt;
            else if (lower.contains("complete")) completed += cnt;
            else if (lower.contains("cancel")) cancelled += cnt;
        }

        Map<String, Long> byDepartment = new LinkedHashMap<>();
        for (Object[] row : deptList) {
            byDepartment.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
        }

        List<Map<String, Object>> overTime = new ArrayList<>();
        for (Object[] row : overTimeList) {
            Map<String, Object> point = new HashMap<>();
            point.put("date", String.valueOf(row[0]));
            point.put("count", ((Number) row[1]).longValue());
            overTime.add(point);
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("totalAppointments", total);
        resp.put("pendingAppointments", pending);
        resp.put("confirmedAppointments", confirmed);
        resp.put("completedAppointments", completed);
        resp.put("cancelledAppointments", cancelled);
        resp.put("byStatus", byStatus);
        resp.put("byDepartment", byDepartment);
        resp.put("overTime", overTime);
        resp.put("fromDate", fromDate != null ? fromDate.toString() : null);
        resp.put("toDate", toDate != null ? toDate.toString() : null);

        return ResponseEntity.ok(resp);
    }

    /**
     * Real database KPI counts for the Admin Dashboard Overview (no mock values).
     */
    @GetMapping("/overview")
    public ResponseEntity<Map<String, Object>> getOverviewKpis(
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdmin(currentUserId);

        long totalPatients = userRepository.findByRole(User.Role.PATIENT).size();
        long totalStaff = userRepository.findAll().stream()
                .filter(u -> u.getRole() != User.Role.PATIENT && u.getRole() != User.Role.ADMIN)
                .count();
        long totalAppointments = appointmentRepository.count();

        List<Object[]> statusList = ticketRepository.countByStatusGroup();
        long totalTickets = 0, openTickets = 0, resolvedTickets = 0;
        for (Object[] row : statusList) {
            String name = String.valueOf(row[0]).toLowerCase();
            long cnt = ((Number) row[1]).longValue();
            totalTickets += cnt;
            if (name.contains("resolv") || name.contains("close")) resolvedTickets += cnt;
            else openTickets += cnt;
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("totalPatients", totalPatients);
        resp.put("totalStaff", totalStaff);
        resp.put("totalTickets", totalTickets);
        resp.put("openTickets", openTickets);
        resp.put("resolvedTickets", resolvedTickets);
        resp.put("totalAppointments", totalAppointments);
        return ResponseEntity.ok(resp);
    }
}
