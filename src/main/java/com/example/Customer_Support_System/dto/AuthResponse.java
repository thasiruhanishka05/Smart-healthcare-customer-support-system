package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private Integer userId;
    private String firstName;
    private String lastName;
    private String email;
    private String role;
    private Integer patientId;
    private Integer staffId;
    private String staffRefNo;
    private String departmentName;
    private String jobPosition;
    private String token;
    private String message;

    public AuthResponse(Integer userId, String firstName, String lastName, String email, String role, Integer patientId, String token, String message) {
        this.userId = userId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.role = role;
        this.patientId = patientId;
        this.token = token;
        this.message = message;
    }
}

