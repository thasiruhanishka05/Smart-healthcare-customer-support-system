package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.ContactInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContactInfoRepository extends JpaRepository<ContactInfo, Integer> {
    Optional<ContactInfo> findFirstByIsActiveTrueOrderByUpdatedAtDesc();
    List<ContactInfo> findAllByOrderByIsActiveDescUpdatedAtDesc();
}

