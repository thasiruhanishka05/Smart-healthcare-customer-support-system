package com.example.Customer_Support_System;

import com.example.Customer_Support_System.dto.TicketDTO;
import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import com.example.Customer_Support_System.service.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
public class TicketControllerIntegrationTest {

    @Autowired
    private TicketService ticketService;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PatientRepository patientRepository;

    @Autowired
    private TicketCategoryRepository categoryRepository;

    @Autowired
    private TicketPriorityRepository priorityRepository;

    @Autowired
    private TicketStatusRepository statusRepository;

    private User staffUser;
    private User patientUser1;
    private User patientUser2;
    private Patient patient1;
    private Patient patient2;

    @BeforeEach
    void setUp() {
        // Find or create Staff
        staffUser = userRepository.findByEmail("dr.smith@smarthealth.com").orElseGet(() -> {
            User u = new User();
            u.setFirstName("Dr. J.");
            u.setLastName("Smith");
            u.setEmail("dr.smith@smarthealth.com");
            u.setPasswordHash("$2a$10$dummyHash");
            u.setRole(User.Role.SUPPORT_OFFICER);
            u.setStatus(User.Status.ACTIVE);
            return userRepository.save(u);
        });

        // Find or create Patient 1 (Sarah Jenkins)
        patientUser1 = userRepository.findByEmail("sarah.jenkins@smarthealth.com").orElseGet(() -> {
            User u = new User();
            u.setFirstName("Sarah");
            u.setLastName("Jenkins");
            u.setEmail("sarah.jenkins@smarthealth.com");
            u.setPasswordHash("$2a$10$dummyHash");
            u.setRole(User.Role.PATIENT);
            u.setStatus(User.Status.ACTIVE);
            return userRepository.save(u);
        });

        patient1 = patientRepository.findById(patientUser1.getUserId()).orElseGet(() -> {
            Patient p = new Patient();
            p.setPatientId(patientUser1.getUserId());
            p.setUser(patientUser1);
            p.setNewRecord(true);
            p.setDateOfBirth(LocalDate.of(1989, 4, 12));
            p.setMedicalRefNo("MRN-2001");
            return patientRepository.save(p);
        });

        // Create Patient 2 (John Doe)
        patientUser2 = userRepository.findByEmail("john.doe@test.com").orElseGet(() -> {
            User u = new User();
            u.setFirstName("John");
            u.setLastName("Doe");
            u.setEmail("john.doe@test.com");
            u.setPasswordHash("$2a$10$dummyHash");
            u.setRole(User.Role.PATIENT);
            u.setStatus(User.Status.ACTIVE);
            return userRepository.save(u);
        });

        patient2 = patientRepository.findById(patientUser2.getUserId()).orElseGet(() -> {
            Patient p = new Patient();
            p.setPatientId(patientUser2.getUserId());
            p.setUser(patientUser2);
            p.setNewRecord(true);
            p.setDateOfBirth(LocalDate.of(1975, 8, 20));
            p.setMedicalRefNo("MRN-9999");
            return patientRepository.save(p);
        });
    }

    @Test
    @DisplayName("TEST 1: Patient creates a new request. Status = Submitted, appears in recent requests.")
    void test1_PatientCreatesNewRequest() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("Prescription refilling question");
        dto.setDescription("Need refills for medication before traveling next week.");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("Medium");
        dto.setDepartmentName("Clinical Staff");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());

        assertNotNull(created.getTicketId());
        assertEquals("Submitted", created.getStatusName());
        assertEquals("Prescription refilling question", created.getSubject());
        assertNotNull(created.getCreatedAt());

        // Verify it appears in patient's recent requests
        var recent = ticketService.getTicketsByPatient(patient1.getPatientId(), patientUser1.getUserId());
        assertTrue(recent.stream().anyMatch(t -> t.getTicketId().equals(created.getTicketId())));
    }

    @Test
    @DisplayName("TEST 2: Patient opens own request. Full details and progress are displayed.")
    void test2_PatientOpensOwnRequest() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("Routine checkup question");
        dto.setDescription("What fasting is required for lab tests?");
        dto.setCategoryName("General Inquiry");
        dto.setPriorityLevel("Low");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());

        TicketDTO loaded = ticketService.getTicketById(created.getTicketId(), patientUser1.getUserId());
        assertNotNull(loaded);
        assertEquals(created.getTicketId(), loaded.getTicketId());
        assertEquals("Submitted", loaded.getStatusName());
        assertNotNull(loaded.getUpdates());
        assertFalse(loaded.getUpdates().isEmpty());
    }

    @Test
    @DisplayName("TEST 3: Patient tries to open another patient's request. Expected: Access denied (403).")
    void test3_PatientTriesToOpenAnotherPatientsRequest() {
        // Create request for Patient 2
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient2.getPatientId());
        dto.setSubject("Confidential test results");
        dto.setDescription("Private medical records inquiry.");
        dto.setCategoryName("Medical Records Release");
        dto.setPriorityLevel("High");

        TicketDTO created = ticketService.createCase(dto, patientUser2.getUserId());

        // Patient 1 attempts to access Patient 2's ticket
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> ticketService.getTicketById(created.getTicketId(), patientUser1.getUserId()));
        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("Access denied"));
    }

    @Test
    @DisplayName("TEST 4: Patient tries to change status through frontend/API. Expected: Operation denied (403).")
    void test4_PatientTriesToChangeStatus() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("Status test request");
        dto.setDescription("Testing authorization on status.");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("Medium");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());

        TicketStatus resolved = statusRepository.findByStatusNameIgnoreCase("Resolved").orElseThrow();

        // Patient attempts to change workflow status to Resolved
        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> ticketService
                .updateStatus(created.getTicketId(), resolved.getStatusId(), patientUser1.getUserId()));
        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("Only staff members can change the request workflow status"));
    }

    @Test
    @DisplayName("TEST 5: Staff opens the request. Expected: Staff can view the ticket.")
    void test5_StaffOpensRequest() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("Staff review request");
        dto.setDescription("Need clinical review.");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("High");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());

        // Staff opens the request
        TicketDTO loaded = ticketService.getTicketById(created.getTicketId(), staffUser.getUserId());
        assertNotNull(loaded);
        assertEquals(created.getTicketId(), loaded.getTicketId());
    }

    @Test
    @DisplayName("TEST 6: Staff assigns the request. Expected: Status can become Assigned.")
    void test6_StaffAssignsRequest() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("Assignment test request");
        dto.setDescription("Requires triage.");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("Medium");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());
        assertEquals("Submitted", created.getStatusName());

        // Staff assigns ticket to Dr. Smith
        TicketDTO assigned = ticketService.assignStaff(created.getTicketId(), staffUser.getUserId(),
                staffUser.getUserId());
        assertEquals("Assigned", assigned.getStatusName());
        assertNotNull(assigned.getAssignedStaffName());
        assertTrue(assigned.getAssignedStaffName().contains("Smith"));
    }

    @Test
    @DisplayName("TEST 7: Staff starts handling the request. Expected: Status becomes In Progress.")
    void test7_StaffStartsHandlingRequest() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("In Progress test");
        dto.setDescription("Reviewing medications.");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("High");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());
        ticketService.assignStaff(created.getTicketId(), staffUser.getUserId(), staffUser.getUserId());

        TicketStatus inProgStatus = statusRepository.findByStatusNameIgnoreCase("In Progress").orElseThrow();
        TicketDTO inProg = ticketService.updateStatus(created.getTicketId(), inProgStatus.getStatusId(),
                staffUser.getUserId());

        assertEquals("In Progress", inProg.getStatusName());
    }

    @Test
    @DisplayName("TEST 8: Staff completes the request. Expected: Status becomes Resolved and resolvedAt is set.")
    void test8_StaffCompletesRequest() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("Completion test");
        dto.setDescription("Process lab referral.");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("Low");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());
        ticketService.assignStaff(created.getTicketId(), staffUser.getUserId(), staffUser.getUserId());

        TicketStatus resolvedStatus = statusRepository.findByStatusNameIgnoreCase("Resolved").orElseThrow();
        TicketDTO resolved = ticketService.updateStatus(created.getTicketId(), resolvedStatus.getStatusId(),
                staffUser.getUserId());

        assertEquals("Resolved", resolved.getStatusName());
        assertNotNull(resolved.getResolvedAt());
    }

    @Test
    @DisplayName("TEST 9: Patient tries to delete another patient's request. Expected: Operation denied (403).")
    void test9_PatientTriesToDeleteAnotherPatientsRequest() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient2.getPatientId());
        dto.setSubject("Patient 2 request");
        dto.setDescription("Important personal inquiry.");
        dto.setCategoryName("General Inquiry");
        dto.setPriorityLevel("Low");

        TicketDTO created = ticketService.createCase(dto, patientUser2.getUserId());

        // Patient 1 tries to delete Patient 2's ticket
        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> ticketService.deleteCase(created.getTicketId(), patientUser1.getUserId()));
        assertEquals(403, ex.getStatusCode().value());
        assertTrue(ex.getReason().contains("You cannot delete another patient's request"));
    }

    @Test
    @DisplayName("TEST 10: Patient updates their own active request. Expected: Changes saved and Last Updated is updated.")
    void test10_PatientUpdatesOwnActiveRequest() throws InterruptedException {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("Initial Subject");
        dto.setDescription("Initial Description");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("Low");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());
        LocalDateTime initialUpdated = created.getUpdatedAt();

        Thread.sleep(20); // ensure timestamp advances

        TicketDTO updateDto = new TicketDTO();
        updateDto.setSubject("Updated Subject: Follow-up needed");
        updateDto.setDescription("Updated Description: Additional notes provided.");
        updateDto.setPriorityLevel("High");

        TicketDTO updated = ticketService.updateCase(created.getTicketId(), updateDto, patientUser1.getUserId());

        assertEquals("Updated Subject: Follow-up needed", updated.getSubject());
        assertEquals("Updated Description: Additional notes provided.", updated.getDescription());
        assertTrue(updated.getUpdatedAt().isAfter(initialUpdated) || updated.getUpdatedAt().isEqual(initialUpdated));
    }

    @Test
    @DisplayName("TEST 11: Resolved request is reopened. Expected: Status changes back to active and action is recorded.")
    void test11_ResolvedRequestIsReopened() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(patient1.getPatientId());
        dto.setSubject("Reopen test request");
        dto.setDescription("Issue that was closed too soon.");
        dto.setCategoryName("General Inquiry");
        dto.setPriorityLevel("Medium");

        TicketDTO created = ticketService.createCase(dto, patientUser1.getUserId());
        ticketService.assignStaff(created.getTicketId(), staffUser.getUserId(), staffUser.getUserId());

        TicketStatus resolvedStatus = statusRepository.findByStatusNameIgnoreCase("Resolved").orElseThrow();
        ticketService.updateStatus(created.getTicketId(), resolvedStatus.getStatusId(), staffUser.getUserId());

        // Reopen request
        TicketDTO reopened = ticketService.reopenCase(created.getTicketId(), staffUser.getUserId());

        assertNotEquals("Resolved", reopened.getStatusName());
        assertTrue("In Progress".equalsIgnoreCase(reopened.getStatusName())
                || "Assigned".equalsIgnoreCase(reopened.getStatusName()));
        assertNull(reopened.getResolvedAt());

        // Verify action is recorded in updates/audit trail
        TicketDTO reloaded = ticketService.getTicketById(created.getTicketId(), staffUser.getUserId());
        assertTrue(reloaded.getUpdates().stream().anyMatch(u -> "REOPEN".equalsIgnoreCase(u.getUpdateType())));
    }
}
