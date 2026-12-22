package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileDTO {
    private Integer userId;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;
    private String role;
    private String status;

    // Patient Fields
    private Integer patientId;
    private String medicalRefNo;
    private LocalDate dateOfBirth;
    private String gender;
    private String street;
    private String city;
    private String state;
    private String postalCode;
    private String address;
    private String contactName; // Emergency Contact Name
    private String contactPhone; // Emergency Contact Phone

    // Staff Fields (Locked / Unchangeable)
    private Integer staffId;
    private String staffRefNo;
    private Integer departmentId;
    private String departmentName;
    private String jobPosition;
}
