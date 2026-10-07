package com.example.Customer_Support_System.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.domain.Persistable;

import java.time.LocalDate;

@Entity
@Table(name = "patient")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Patient implements Persistable<Integer> {

    @Id
    @Column(name = "patient_id")
    private Integer patientId;   // Same value as the linked User.user_id

    @OneToOne(fetch = FetchType.LAZY)
    @MapsId  // tells JPA: patientId IS the user_id, no separate auto-increment
    @JoinColumn(name = "patient_id")
    private User user;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "gender", length = 20)
    private String gender;

    @Column(name = "street")
    private String street;

    @Column(name = "city")
    private String city;

    @Column(name = "state")
    private String state;

    @Column(name = "postal_code")
    private String postalCode;

    @Column(name = "blood_group", length = 10)
    private String bloodGroup;

    @Column(name = "medical_ref_no", unique = true, length = 50)
    private String medicalRefNo;

    @Column(name = "contact_name")
    private String contactName;

    @Column(name = "contact_phone")
    private String contactPhone;

    @Transient
    private boolean isNewRecord = false;

    @Override
    public Integer getId() {
        return this.patientId;
    }

    @Override
    public boolean isNew() {
        return this.isNewRecord || this.patientId == null;
    }
}