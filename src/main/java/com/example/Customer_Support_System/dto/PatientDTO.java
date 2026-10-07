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
public class PatientDTO {

    private Integer patientId;
    private String fullName;      // combined from User.firstName + lastName, for display
    private LocalDate dateOfBirth;
    private String gender;
    private String bloodGroup;
    private String medicalRefNo;
}