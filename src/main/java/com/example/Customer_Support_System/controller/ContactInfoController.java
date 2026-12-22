package com.example.Customer_Support_System.controller;

import com.example.Customer_Support_System.entity.ContactInfo;
import com.example.Customer_Support_System.entity.User;
import com.example.Customer_Support_System.repository.ContactInfoRepository;
import com.example.Customer_Support_System.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/contact")
@CrossOrigin(origins = "*")
public class ContactInfoController {

    private final ContactInfoRepository contactInfoRepository;
    private final UserRepository userRepository;

    public ContactInfoController(ContactInfoRepository contactInfoRepository,
                                 UserRepository userRepository) {
        this.contactInfoRepository = contactInfoRepository;
        this.userRepository = userRepository;
    }

    /**
     * Public endpoint consumed by the homepage Contact Us section.
     * Returns the currently active contact configuration stored in MySQL.
     */
    @GetMapping("/public")
    public ResponseEntity<ContactInfo> getPublicContactInfo() {
        return contactInfoRepository.findFirstByIsActiveTrueOrderByUpdatedAtDesc()
                .or(() -> contactInfoRepository.findAllByOrderByIsActiveDescUpdatedAtDesc().stream().findFirst())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    @GetMapping
    public ResponseEntity<List<ContactInfo>> getAllContactInfo() {
        return ResponseEntity.ok(contactInfoRepository.findAllByOrderByIsActiveDescUpdatedAtDesc());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ContactInfo> getContactInfoById(@PathVariable Integer id) {
        return contactInfoRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact record not found"));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ContactInfo> createContactInfo(
            @RequestBody ContactInfo payload,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdminIfProvided(currentUserId);
        validatePayload(payload);

        ContactInfo entity = new ContactInfo();
        applyFields(entity, payload);

        boolean shouldActivate = Boolean.TRUE.equals(payload.getIsActive()) || contactInfoRepository.count() == 0;
        if (shouldActivate) {
            deactivateAll();
        }
        entity.setIsActive(shouldActivate);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());

        ContactInfo saved = contactInfoRepository.save(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<ContactInfo> updateContactInfo(
            @PathVariable Integer id,
            @RequestBody ContactInfo payload,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdminIfProvided(currentUserId);
        validatePayload(payload);

        ContactInfo existing = contactInfoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact record not found"));

        applyFields(existing, payload);

        if (payload.getIsActive() != null) {
            if (Boolean.TRUE.equals(payload.getIsActive())) {
                deactivateAllExcept(id);
                existing.setIsActive(true);
            } else {
                existing.setIsActive(false);
            }
        }
        existing.setUpdatedAt(LocalDateTime.now());

        return ResponseEntity.ok(contactInfoRepository.save(existing));
    }

    @PatchMapping("/{id}/activate")
    @Transactional
    public ResponseEntity<ContactInfo> activateContactInfo(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdminIfProvided(currentUserId);

        ContactInfo target = contactInfoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact record not found"));

        deactivateAllExcept(id);
        target.setIsActive(true);
        target.setUpdatedAt(LocalDateTime.now());
        return ResponseEntity.ok(contactInfoRepository.save(target));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Map<String, String>> deleteContactInfo(
            @PathVariable Integer id,
            @RequestHeader(value = "X-User-Id", required = false) Integer currentUserId) {
        requireAdminIfProvided(currentUserId);

        ContactInfo target = contactInfoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contact record not found"));

        boolean wasActive = Boolean.TRUE.equals(target.getIsActive());
        contactInfoRepository.delete(target);

        if (wasActive) {
            contactInfoRepository.findAllByOrderByIsActiveDescUpdatedAtDesc().stream().findFirst().ifPresent(next -> {
                next.setIsActive(true);
                next.setUpdatedAt(LocalDateTime.now());
                contactInfoRepository.save(next);
            });
        }

        return ResponseEntity.ok(Map.of("message", "Contact information deleted successfully"));
    }

    private void requireAdminIfProvided(Integer currentUserId) {
        if (currentUserId == null) return;
        User user = userRepository.findById(currentUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid user"));
        if (user.getRole() != User.Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only administrators can manage contact information");
        }
    }

    private void validatePayload(ContactInfo payload) {
        if (payload == null || payload.getCenterName() == null || payload.getCenterName().trim().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Healthcare Center / System Name is required");
        }
    }

    private void applyFields(ContactInfo target, ContactInfo src) {
        target.setCenterName(trimOrNull(src.getCenterName()));
        target.setPhoneNumber(trimOrNull(src.getPhoneNumber()));
        target.setAltPhoneNumber(trimOrNull(src.getAltPhoneNumber()));
        target.setEmail(trimOrNull(src.getEmail()));
        target.setSupportEmail(trimOrNull(src.getSupportEmail()));
        target.setPhysicalAddress(trimOrNull(src.getPhysicalAddress()));
        target.setOpeningHours(trimOrNull(src.getOpeningHours()));
        target.setWorkingDays(trimOrNull(src.getWorkingDays()));
        target.setEmergencyContact(trimOrNull(src.getEmergencyContact()));
        target.setMapLink(trimOrNull(src.getMapLink()));
        target.setSocialLinksJson(src.getSocialLinksJson() != null ? src.getSocialLinksJson().trim() : "[]");
    }

    private String trimOrNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private void deactivateAll() {
        List<ContactInfo> all = contactInfoRepository.findAll();
        for (ContactInfo c : all) {
            if (Boolean.TRUE.equals(c.getIsActive())) {
                c.setIsActive(false);
                contactInfoRepository.save(c);
            }
        }
    }

    private void deactivateAllExcept(Integer activeId) {
        List<ContactInfo> all = contactInfoRepository.findAll();
        for (ContactInfo c : all) {
            boolean shouldBeActive = c.getContactId().equals(activeId);
            if (!shouldBeActive && Boolean.TRUE.equals(c.getIsActive())) {
                c.setIsActive(false);
                contactInfoRepository.save(c);
            }
        }
    }
}
