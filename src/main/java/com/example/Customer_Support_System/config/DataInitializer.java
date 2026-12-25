package com.example.Customer_Support_System.config;

import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Initializes essential system reference/lookup data only.
 * No mock/demo patients, staff, tickets, appointments, messages, or articles are seeded.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final TicketCategoryRepository categoryRepository;
    private final TicketPriorityRepository priorityRepository;
    private final TicketStatusRepository statusRepository;
    private final DepartmentRepository departmentRepository;
    private final KnowledgeCategoryRepository knowledgeCategoryRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @PersistenceContext
    private EntityManager entityManager;

    public DataInitializer(TicketCategoryRepository categoryRepository,
                           TicketPriorityRepository priorityRepository,
                           TicketStatusRepository statusRepository,
                           DepartmentRepository departmentRepository,
                           KnowledgeCategoryRepository knowledgeCategoryRepository,
                           UserRepository userRepository,
                           PasswordEncoder passwordEncoder) {
        this.categoryRepository = categoryRepository;
        this.priorityRepository = priorityRepository;
        this.statusRepository = statusRepository;
        this.departmentRepository = departmentRepository;
        this.knowledgeCategoryRepository = knowledgeCategoryRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        // 1. Essential ticket categories (lookup values only)
        seedCategory("Appointment Issue", "Issues related to clinical scheduling");
        seedCategory("Billing Problem", "Invoice or payment disputes");
        seedCategory("Laboratory Report Delay", "Delays in test results");
        seedCategory("Pharmacy Complaint", "Medication or prescription issues");
        seedCategory("Emergency Assistance", "Urgent care requests");
        seedCategory("Insurance Inquiry", "Insurance verification and claims");
        seedCategory("Medical Record Request", "Access to medical records");

        // 2. Essential ticket priorities (lookup values only)
        seedPriority("LOW", 48);
        seedPriority("MEDIUM", 24);
        seedPriority("HIGH", 8);
        seedPriority("URGENT", 4);

        // 3. Essential ticket statuses (lookup values only)
        seedStatus("NEW");
        seedStatus("ASSIGNED");
        seedStatus("IN_PROGRESS");
        seedStatus("WAITING_FOR_PATIENT");
        seedStatus("ESCALATED");
        seedStatus("RESOLVED");
        seedStatus("CLOSED");
        seedStatus("REOPENED");

        // 4. Essential knowledge categories (lookup values only)
        seedKnowledgeCategory("FAQs", "Frequently asked questions", "help-circle");
        seedKnowledgeCategory("Hospital Policies", "Rules and regulations", "book");
        seedKnowledgeCategory("Medicine Information", "Medicine guidelines and details", "pill");
        seedKnowledgeCategory("Health Articles", "General health and wellness tips", "heart");
        seedKnowledgeCategory("Common Procedures", "Information about common hospital procedures", "activity");
        seedKnowledgeCategory("Insurance Guides", "Insurance and billing guidance", "shield");
        seedKnowledgeCategory("Forms", "Downloadable hospital forms", "file-text");

        // 5. Provision/update the Admin account only when ADMIN_PASSWORD is provided via environment variable.
        // Never uses a default password, never creates duplicates, and never logs the password.
        String adminPassword = System.getenv("ADMIN_PASSWORD");
        if (adminPassword != null && !adminPassword.isBlank()) {
            String envAdminEmail = System.getenv("ADMIN_EMAIL");
            String adminEmail = (envAdminEmail != null && !envAdminEmail.isBlank())
                    ? envAdminEmail.trim()
                    : "admin@gmail.com";

            User admin = userRepository.findByEmail(adminEmail).orElse(null);
            if (admin != null) {
                admin.setPasswordHash(passwordEncoder.encode(adminPassword));
                userRepository.save(admin);
            } else {
                admin = new User();
                admin.setFirstName("System");
                admin.setLastName("Admin");
                admin.setEmail(adminEmail);
                admin.setPasswordHash(passwordEncoder.encode(adminPassword));
                admin.setRole(User.Role.ADMIN);
                admin.setStatus(User.Status.ACTIVE);
                admin.setCreatedAt(LocalDateTime.now());
                userRepository.save(admin);
            }
        }

        // 6. Ensure legacy staff rows created before approval workflow have APPROVED status
        try {
            entityManager.createNativeQuery(
                    "UPDATE staff SET approval_status = 'APPROVED' WHERE approval_status IS NULL"
            ).executeUpdate();
        } catch (Exception ignored) {
        }
    }

    private void seedCategory(String name, String description) {
        if (categoryRepository.findByNameIgnoreCase(name).isEmpty()) {
            categoryRepository.save(new TicketCategory(null, name, description));
        }
    }

    private void seedPriority(String levelName, int slaHours) {
        if (priorityRepository.findByLevelNameIgnoreCase(levelName).isEmpty()) {
            priorityRepository.save(new TicketPriority(null, levelName, slaHours));
        }
    }

    private void seedStatus(String statusName) {
        if (statusRepository.findByStatusNameIgnoreCase(statusName).isEmpty()) {
            statusRepository.save(new TicketStatus(null, statusName));
        }
    }

    private void seedKnowledgeCategory(String name, String description, String icon) {
        if (knowledgeCategoryRepository.findByNameIgnoreCase(name).isEmpty()) {
            KnowledgeCategory cat = new KnowledgeCategory();
            cat.setName(name);
            cat.setDescription(description);
            cat.setIconName(icon);
            knowledgeCategoryRepository.save(cat);
        }
    }
}
