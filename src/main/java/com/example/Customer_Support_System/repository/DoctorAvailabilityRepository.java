package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.DoctorAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DoctorAvailabilityRepository extends JpaRepository<DoctorAvailability, Integer> {

    List<DoctorAvailability> findByDoctorDoctorIdAndIsActiveTrue(Integer doctorId);

    List<DoctorAvailability> findByDoctorDoctorId(Integer doctorId);

    List<DoctorAvailability> findByDoctorDoctorIdAndDayOfWeekAndIsActiveTrue(Integer doctorId, DoctorAvailability.DayOfWeek dayOfWeek);
}
