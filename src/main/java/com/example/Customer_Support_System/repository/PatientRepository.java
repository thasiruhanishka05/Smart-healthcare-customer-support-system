package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Integer> {

    Optional<Patient> findByMedicalRefNo(String medicalRefNo);
}
