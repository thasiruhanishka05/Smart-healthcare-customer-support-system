package com.example.Customer_Support_System;

import com.example.Customer_Support_System.Mapper.TicketMapper;
import com.example.Customer_Support_System.dto.TicketDTO;
import com.example.Customer_Support_System.entity.*;
import com.example.Customer_Support_System.repository.*;
import com.example.Customer_Support_System.service.TicketServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock
    private TicketRepository ticketRepository;
    @Mock
    private TicketCategoryRepository categoryRepository;
    @Mock
    private TicketPriorityRepository priorityRepository;
    @Mock
    private TicketStatusRepository statusRepository;
    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private PatientRepository patientRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TicketUpdateRepository updateRepository;
    @Mock
    private TicketAttachmentRepository attachmentRepository;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private FeedbackRepository feedbackRepository;
    @Mock
    private FeedbackCommentRepository feedbackCommentRepository;
    @Mock
    private ServiceRequestRepository serviceRequestRepository;
    @Mock
    private PatientReportRepository patientReportRepository;
    @Mock
    private com.example.Customer_Support_System.service.NotificationService notificationService;
    @Spy
    private TicketMapper ticketMapper;

    @InjectMocks
    private TicketServiceImpl ticketService;

    private Patient testPatient;
    private User testUser;
    private User staffUser;
    private TicketCategory testCategory;
    private TicketPriority testPriority;
    private TicketStatus testStatus;
    private Ticket testTicket;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setUserId(2);
        testUser.setFirstName("Sarah");
        testUser.setLastName("Jenkins");
        testUser.setEmail("sarah@example.com");
        testUser.setRole(User.Role.PATIENT);

        staffUser = new User();
        staffUser.setUserId(1);
        staffUser.setFirstName("Dr. J.");
        staffUser.setLastName("Smith");
        staffUser.setEmail("dr.smith@smarthealth.com");
        staffUser.setRole(User.Role.SUPPORT_OFFICER);

        testPatient = new Patient();
        testPatient.setPatientId(2);
        testPatient.setUser(testUser);
        testPatient.setDateOfBirth(LocalDate.of(1990, 1, 1));
        testPatient.setMedicalRefNo("MRN-2002");

        testCategory = new TicketCategory(1, "Clinical Scheduling", "Visits and scheduling");
        testPriority = new TicketPriority(2, "Medium", 24);
        testStatus = new TicketStatus(1, "Submitted");

        testTicket = new Ticket();
        testTicket.setTicketId(10);
        testTicket.setSubject("Test Subject");
        testTicket.setDescription("Test Description");
        testTicket.setPatient(testPatient);
        testTicket.setCategory(testCategory);
        testTicket.setPriority(testPriority);
        testTicket.setStatus(testStatus);
        testTicket.setCreatedAt(LocalDateTime.now());
        testTicket.setUpdatedAt(LocalDateTime.now());
    }

    @Test
    void testCreateCase_Success() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(2);
        dto.setSubject("Need appointment");
        dto.setDescription("Experiencing symptoms");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("Medium");

        when(patientRepository.findById(2)).thenReturn(Optional.of(testPatient));
        when(categoryRepository.findByNameIgnoreCase("Clinical Scheduling")).thenReturn(Optional.of(testCategory));
        when(priorityRepository.findByLevelNameIgnoreCase("Medium")).thenReturn(Optional.of(testPriority));
        when(statusRepository.findByStatusNameIgnoreCase("Submitted")).thenReturn(Optional.of(testStatus));
        when(updateRepository.save(any(TicketUpdate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> {
            Ticket t = inv.getArgument(0);
            t.setTicketId(101);
            return t;
        });

        TicketDTO result = ticketService.createCase(dto);

        assertNotNull(result);
        assertEquals(101, result.getTicketId());
        assertEquals("Need appointment", result.getSubject());
        assertEquals("Sarah Jenkins", result.getPatientName());
        assertEquals("Submitted", result.getStatusName());
    }

    @Test
    void testGetTicketById_Success() {
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));

        TicketDTO result = ticketService.getTicketById(10);

        assertNotNull(result);
        assertEquals(10, result.getTicketId());
        assertEquals("Test Subject", result.getSubject());
    }

    @Test
    void testGetTicketById_NotFound() {
        when(ticketRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> ticketService.getTicketById(999));
    }

    @Test
    void testGetTicketById_AccessDeniedForOtherPatient() {
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));

        User otherPatient = new User();
        otherPatient.setUserId(99);
        otherPatient.setRole(User.Role.PATIENT);
        when(userRepository.findById(99)).thenReturn(Optional.of(otherPatient));

        assertThrows(ResponseStatusException.class, () -> ticketService.getTicketById(10, 99));
    }

    @Test
    void testGetAllTickets() {
        when(ticketRepository.findAll(any(Sort.class))).thenReturn(List.of(testTicket));

        List<TicketDTO> results = ticketService.getAllTickets();

        assertEquals(1, results.size());
        assertEquals(10, results.get(0).getTicketId());
    }

    @Test
    void testCategorizeCase() {
        TicketCategory newCat = new TicketCategory(2, "Billing & Insurance", "Billing queries");
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));
        when(categoryRepository.findById(2)).thenReturn(Optional.of(newCat));
        when(updateRepository.save(any(TicketUpdate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketDTO result = ticketService.categorizeCase(10, 2);

        assertEquals("Billing & Insurance", result.getCategoryName());
    }

    @Test
    void testSetPriority() {
        TicketPriority urgent = new TicketPriority(4, "Urgent", 4);
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));
        when(priorityRepository.findById(4)).thenReturn(Optional.of(urgent));
        when(updateRepository.save(any(TicketUpdate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketDTO result = ticketService.setPriority(10, 4);

        assertEquals("Urgent", result.getPriorityLevel());
    }

    @Test
    void testUpdateStatus_Resolved() {
        TicketStatus resolved = new TicketStatus(5, "Resolved");
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));
        when(statusRepository.findById(5)).thenReturn(Optional.of(resolved));
        when(updateRepository.save(any(TicketUpdate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketDTO result = ticketService.updateStatus(10, 5);

        assertEquals("Resolved", result.getStatusName());
        assertNotNull(result.getResolvedAt());
    }

    @Test
    void testUpdateStatus_PatientDenied() {
        TicketStatus inProg = new TicketStatus(3, "In Progress");
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));
        when(statusRepository.findById(3)).thenReturn(Optional.of(inProg));
        when(userRepository.findById(2)).thenReturn(Optional.of(testUser));

        assertThrows(ResponseStatusException.class, () -> ticketService.updateStatus(10, 3, 2));
    }

    @Test
    void testDeleteCase_HardDelete() {
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));
        when(userRepository.findById(2)).thenReturn(Optional.of(testUser));

        ticketService.deleteCase(10, 2);

        verify(ticketRepository).delete(testTicket);
    }

    @Test
    void testCreateCase_StaffDenied() {
        TicketDTO dto = new TicketDTO();
        dto.setPatientId(2);
        dto.setSubject("Staff attempt");
        dto.setDescription("Staff should not create requests");
        dto.setCategoryName("Clinical Scheduling");
        dto.setPriorityLevel("Medium");

        when(userRepository.findById(1)).thenReturn(Optional.of(staffUser));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                ticketService.createCase(dto, 1)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Staff members cannot create service requests"));
    }

    @Test
    void testDeleteCase_StaffDenied() {
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));
        when(userRepository.findById(1)).thenReturn(Optional.of(staffUser));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () ->
                ticketService.deleteCase(10, 1)
        );
        assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
        assertTrue(ex.getReason().contains("Staff members cannot delete service requests"));
    }

    @Test
    void testReopenCase() {
        testTicket.setStatus(new TicketStatus(5, "Resolved"));
        testTicket.setResolvedAt(LocalDateTime.now().minusDays(1));

        TicketStatus inProg = new TicketStatus(3, "In Progress");
        when(ticketRepository.findById(10)).thenReturn(Optional.of(testTicket));
        when(statusRepository.findByStatusNameIgnoreCase("In Progress")).thenReturn(Optional.of(inProg));
        when(updateRepository.save(any(TicketUpdate.class))).thenAnswer(inv -> inv.getArgument(0));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(inv -> inv.getArgument(0));

        TicketDTO result = ticketService.reopenCase(10);

        assertEquals("In Progress", result.getStatusName());
        assertNull(result.getResolvedAt());
    }
}
