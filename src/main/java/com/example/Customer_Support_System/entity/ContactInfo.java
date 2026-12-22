package com.example.Customer_Support_System.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "contact_info")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ContactInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "contact_id")
    private Integer contactId;

    @Column(name = "center_name", nullable = false, length = 150)
    private String centerName;

    @Column(name = "phone_number", length = 60)
    private String phoneNumber;

    @Column(name = "alt_phone_number", length = 60)
    private String altPhoneNumber;

    @Column(name = "email", length = 150)
    private String email;

    @Column(name = "support_email", length = 150)
    private String supportEmail;

    @Column(name = "physical_address", columnDefinition = "TEXT")
    private String physicalAddress;

    @Column(name = "opening_hours", length = 150)
    private String openingHours;

    @Column(name = "working_days", length = 150)
    private String workingDays;

    @Column(name = "emergency_contact", length = 180)
    private String emergencyContact;

    @Column(name = "map_link", length = 600)
    private String mapLink;

    @Column(name = "social_links_json", columnDefinition = "TEXT")
    private String socialLinksJson;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        if (updatedAt == null) updatedAt = now;
        if (isActive == null) isActive = true;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
