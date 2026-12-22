package com.example.Customer_Support_System;

import com.example.Customer_Support_System.controller.ContactInfoController;
import com.example.Customer_Support_System.entity.ContactInfo;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.ContactInfoRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ContactInfoControllerTest {

    private ContactInfoRepository contactInfoRepository;
    private UserRepository userRepository;
    private ContactInfoController controller;
    private User adminUser;
    private User patientUser;

    @BeforeEach
    void setUp() {
        contactInfoRepository = Mockito.mock(ContactInfoRepository.class);
        userRepository = Mockito.mock(UserRepository.class);
        controller = new ContactInfoController(contactInfoRepository, userRepository);

        adminUser = new User();
        adminUser.setUserId(1);
        adminUser.setRole(User.Role.ADMIN);

        patientUser = new User();
        patientUser.setUserId(2);
        patientUser.setRole(User.Role.PATIENT);
    }

    @Test
    void publicEndpointReturnsActiveContactInfo() {
        ContactInfo ci = new ContactInfo();
        ci.setContactId(10);
        ci.setCenterName("MedCare Center");
        ci.setPhoneNumber("0771234567");
        ci.setIsActive(true);

        when(contactInfoRepository.findFirstByIsActiveTrueOrderByUpdatedAtDesc()).thenReturn(Optional.of(ci));

        ResponseEntity<ContactInfo> res = controller.getPublicContactInfo();
        assertEquals(200, res.getStatusCode().value());
        assertNotNull(res.getBody());
        assertEquals("0771234567", res.getBody().getPhoneNumber());
    }

    @Test
    void adminCanUpdateContactPhoneNumber() {
        ContactInfo existing = new ContactInfo();
        existing.setContactId(1);
        existing.setCenterName("MedCare Center");
        existing.setPhoneNumber("0112345678");
        existing.setIsActive(true);

        ContactInfo update = new ContactInfo();
        update.setCenterName("MedCare Center");
        update.setPhoneNumber("0771234567");
        update.setIsActive(true);

        when(userRepository.findById(1)).thenReturn(Optional.of(adminUser));
        when(contactInfoRepository.findById(1)).thenReturn(Optional.of(existing));
        when(contactInfoRepository.findAll()).thenReturn(List.of(existing));
        when(contactInfoRepository.save(any(ContactInfo.class))).thenAnswer(inv -> inv.getArgument(0));

        ResponseEntity<ContactInfo> res = controller.updateContactInfo(1, update, 1);
        assertEquals(200, res.getStatusCode().value());
        assertEquals("0771234567", res.getBody().getPhoneNumber());
    }

    @Test
    void patientCannotModifyContactInfo() {
        ContactInfo payload = new ContactInfo();
        payload.setCenterName("Unauthorized Edit");
        when(userRepository.findById(2)).thenReturn(Optional.of(patientUser));

        assertThrows(ResponseStatusException.class, () -> controller.createContactInfo(payload, 2));
        verify(contactInfoRepository, never()).save(any());
    }

    @Test
    void createRequiresCenterName() {
        ContactInfo payload = new ContactInfo();
        payload.setCenterName("   ");
        when(userRepository.findById(1)).thenReturn(Optional.of(adminUser));

        assertThrows(ResponseStatusException.class, () -> controller.createContactInfo(payload, 1));
    }
}
