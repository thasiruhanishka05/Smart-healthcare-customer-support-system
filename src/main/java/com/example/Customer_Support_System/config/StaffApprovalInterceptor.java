package com.example.Customer_Support_System.config;

import com.example.Customer_Support_System.entity.Staff;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.StaffRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Optional;

/**
 * Blocks Pending, Rejected, or Suspended staff members from calling protected backend APIs.
 */
@Component
public class StaffApprovalInterceptor implements HandlerInterceptor {

    private final UserRepository userRepository;
    private final StaffRepository staffRepository;

    public StaffApprovalInterceptor(UserRepository userRepository, StaffRepository staffRepository) {
        this.userRepository = userRepository;
        this.staffRepository = staffRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) return true;

        String path = request.getRequestURI();
        if (path == null || !path.startsWith("/api/")) return true;

        // Public / auth endpoints allowed without approval check
        if (path.startsWith("/api/auth/login")
                || path.startsWith("/api/auth/logout")
                || path.startsWith("/api/auth/signup")
                || path.startsWith("/api/contact/public")) {
            return true;
        }

        String userIdHeader = request.getHeader("X-User-Id");
        if (userIdHeader == null || userIdHeader.trim().isEmpty()) {
            return true;
        }

        int userId;
        try {
            userId = Integer.parseInt(userIdHeader.trim());
        } catch (NumberFormatException ex) {
            return true;
        }

        Optional<User> userOpt = userRepository.findById(userId);
        if (userOpt.isEmpty()) return true;

        User user = userOpt.get();
        if (user.getRole() == User.Role.PATIENT || user.getRole() == User.Role.ADMIN) {
            return true;
        }

        Optional<Staff> staffOpt = staffRepository.findById(user.getUserId());
        if (staffOpt.isPresent() && staffOpt.get().getApprovalStatus() != null) {
            Staff.ApprovalStatus status = staffOpt.get().getApprovalStatus();
            if (status == Staff.ApprovalStatus.PENDING) {
                writeForbidden(response, "Your account is waiting for Admin approval. Please wait until the Admin approves your registration.");
                return false;
            }
            if (status == Staff.ApprovalStatus.REJECTED) {
                writeForbidden(response, "Your registration request has been rejected. Please contact the Administrator for further information.");
                return false;
            }
            if (status == Staff.ApprovalStatus.SUSPENDED) {
                writeForbidden(response, "Your account is suspended or inactive. Please contact the Administrator.");
                return false;
            }
        }

        if (user.getStatus() == User.Status.SUSPENDED) {
            writeForbidden(response, "Your account is suspended or inactive. Please contact the Administrator.");
            return false;
        }

        return true;
    }

    private void writeForbidden(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"status\":403,\"message\":\"" + message.replace("\"", "\\\"") + "\"}");
    }
}
