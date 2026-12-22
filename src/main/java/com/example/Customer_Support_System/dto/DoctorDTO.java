package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DoctorDTO {
    private Integer doctorId;
    private Integer userId;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phone;
    private String specialization;
    private String biography;
    private Integer departmentId;
    private String departmentName;
    private BigDecimal consultationFee;
    private Integer yearsExperience;
    private String qualification;
    private Boolean isAvailable;
}
