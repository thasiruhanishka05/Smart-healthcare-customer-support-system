package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Doctor;
import com.example.Customer_Support_System.entity.Department;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Integer> {

    List<Doctor> findByDepartment(Department department);

    List<Doctor> findByIsAvailableTrue();

    Optional<Doctor> findByUserUserId(Integer userId);

    @Query("SELECT d FROM Doctor d JOIN FETCH d.user JOIN FETCH d.department WHERE d.isAvailable = true")
    List<Doctor> findAllAvailableWithDetails();

    @Query("SELECT d FROM Doctor d JOIN FETCH d.user u WHERE d.department.departmentId = :departmentId")
    List<Doctor> findByDepartmentId(Integer departmentId);
}
