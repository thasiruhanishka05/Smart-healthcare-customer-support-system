package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.Staff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StaffRepository extends JpaRepository<Staff, Integer> {
    Optional<Staff> findByStaffRefNo(String staffRefNo);
    List<Staff> findByApprovalStatus(Staff.ApprovalStatus status);
    long countByApprovalStatus(Staff.ApprovalStatus status);
}
