package com.example.Customer_Support_System.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${app.mail.from:}")
    private String fromAddress;

    @Value("${app.mail.admin-email:admin@smarthealth.com}")
    private String adminEmail;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    public EmailNotificationService(ObjectProvider<JavaMailSender> mailSenderProvider) {
        this.mailSenderProvider = mailSenderProvider;
    }

    public record EmailResult(boolean sent, String message) {}

    public EmailResult sendNewStaffRegistrationAdminAlert(String staffName,
                                                          String staffEmail,
                                                          String staffPosition,
                                                          LocalDateTime registeredAt) {
        String dateText = registeredAt != null ? registeredAt.format(DATE_FMT) : LocalDateTime.now().format(DATE_FMT);
        String subject = "New Staff Registration Request – Approval Required";
        String body = "A new staff member has registered in the Healthcare Customer Support System.\n\n"
                + "Staff Name: " + safe(staffName) + "\n"
                + "Email: " + safe(staffEmail) + "\n"
                + "Position: " + safe(staffPosition) + "\n"
                + "Registration Date: " + dateText + "\n\n"
                + "Please log in to the Admin Dashboard to review and approve or reject this registration request:\n"
                + baseUrl + "/admin-dashboard.html";

        return sendPlainEmail(adminEmail, subject, body);
    }

    public EmailResult sendStaffApprovalEmail(String staffEmail, String staffName) {
        String subject = "Your Healthcare Support System Account Has Been Approved";
        String body = "Dear " + safe(staffName) + ",\n\n"
                + "Your staff registration request has been approved by the Admin.\n\n"
                + "You can now log in to the Healthcare Customer Support System using your registered email address and password.\n"
                + "Login here: " + baseUrl + "/login.html\n\n"
                + "Welcome to our Healthcare Support Team!";

        return sendPlainEmail(staffEmail, subject, body);
    }

    public EmailResult sendStaffRejectionEmail(String staffEmail, String staffName, String reason) {
        String subject = "Update on Your Healthcare Support System Staff Registration";
        String reasonBlock = (reason != null && !reason.trim().isEmpty())
                ? "\nReason provided: " + reason.trim() + "\n"
                : "";
        String body = "Dear " + safe(staffName) + ",\n\n"
                + "Thank you for your interest in joining the Healthcare Customer Support System.\n"
                + "Unfortunately, your staff registration request has been rejected by the Administrator."
                + reasonBlock + "\n"
                + "If you believe this was a mistake or need further information, please contact the Administrator.";

        return sendPlainEmail(staffEmail, subject, body);
    }

    private EmailResult sendPlainEmail(String to, String subject, String body) {
        if (to == null || to.trim().isEmpty()) {
            return new EmailResult(false, "Recipient email address is missing.");
        }
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
        if (mailSender == null || mailUsername == null || mailUsername.trim().isEmpty()
                || mailPassword == null || mailPassword.trim().isEmpty()) {
            String msg = "SMTP email credentials (MAIL_USERNAME / MAIL_PASSWORD) are not configured on the server; email was not sent.";
            log.warn("{} Intended recipient: {} | Subject: {}", msg, to, subject);
            return new EmailResult(false, msg);
        }

        try {
            SimpleMailMessage mail = new SimpleMailMessage();
            String sender = (fromAddress != null && !fromAddress.trim().isEmpty()) ? fromAddress.trim() : mailUsername.trim();
            mail.setFrom(sender);
            mail.setTo(to.trim());
            mail.setSubject(subject);
            mail.setText(body);
            mailSender.send(mail);
            log.info("Email sent successfully to {} | Subject: {}", to, subject);
            return new EmailResult(true, "Email notification sent to " + to.trim() + ".");
        } catch (Exception ex) {
            String msg = "Failed to send email to " + to.trim() + ": " + ex.getMessage();
            log.error(msg, ex);
            return new EmailResult(false, msg);
        }
    }

    private String safe(String value) {
        return (value == null || value.trim().isEmpty()) ? "Not specified" : value.trim();
    }
}
