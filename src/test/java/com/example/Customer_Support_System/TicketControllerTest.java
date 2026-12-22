package com.example.Customer_Support_System;

import com.example.Customer_Support_System.controller.TicketController;
import com.example.Customer_Support_System.dto.TicketDTO;
import com.example.Customer_Support_System.service.TicketService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketControllerTest {

    @Mock
    private TicketService ticketService;

    @InjectMocks
    private TicketController ticketController;

    private TicketDTO sampleDto;

    @BeforeEach
    void setUp() {
        sampleDto = new TicketDTO();
        sampleDto.setTicketId(1);
        sampleDto.setSubject("Prescription Issue");
        sampleDto.setCategoryName("Clinical Scheduling");
        sampleDto.setPriorityLevel("High");
        sampleDto.setStatusName("Open");
    }

    @Test
    void testGetAllTickets() {
        when(ticketService.getAllTickets()).thenReturn(List.of(sampleDto));

        ResponseEntity<List<TicketDTO>> response = ticketController.getAllTickets();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals("Prescription Issue", response.getBody().get(0).getSubject());
        verify(ticketService).getAllTickets();
    }

    @Test
    void testGetTicketById() {
        when(ticketService.getTicketById(1)).thenReturn(sampleDto);

        ResponseEntity<TicketDTO> response = ticketController.getTicketById(1);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().getTicketId());
        verify(ticketService).getTicketById(1);
    }

    @Test
    void testCreateCase() {
        when(ticketService.createCase(sampleDto)).thenReturn(sampleDto);

        ResponseEntity<TicketDTO> response = ticketController.createCase(sampleDto);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().getTicketId());
        verify(ticketService).createCase(sampleDto);
    }

    @Test
    void testCategorizeCase() {
        when(ticketService.categorizeCase(1, 2)).thenReturn(sampleDto);

        ResponseEntity<TicketDTO> response = ticketController.categorizeCase(1, 2);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(ticketService).categorizeCase(1, 2);
    }

    @Test
    void testSetPriority() {
        when(ticketService.setPriority(1, 4)).thenReturn(sampleDto);

        ResponseEntity<TicketDTO> response = ticketController.setPriority(1, 4);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(ticketService).setPriority(1, 4);
    }

    @Test
    void testUpdateStatus() {
        when(ticketService.updateStatus(1, 3)).thenReturn(sampleDto);

        ResponseEntity<TicketDTO> response = ticketController.updateStatus(1, 3);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(ticketService).updateStatus(1, 3);
    }

    @Test
    void testEscalateCase() {
        when(ticketService.escalateCase(1, 5, "Needs physician review")).thenReturn(sampleDto);

        ResponseEntity<TicketDTO> response = ticketController.escalateCase(1, 5, "Needs physician review");

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(ticketService).escalateCase(1, 5, "Needs physician review");
    }

    @Test
    void testReopenCase() {
        when(ticketService.reopenCase(1)).thenReturn(sampleDto);

        ResponseEntity<TicketDTO> response = ticketController.reopenCase(1);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(ticketService).reopenCase(1);
    }
}
