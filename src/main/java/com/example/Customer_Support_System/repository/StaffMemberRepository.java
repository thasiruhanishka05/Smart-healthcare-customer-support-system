package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.StaffMember;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffMemberRepository extends JpaRepository<StaffMember, Long> {
}
