package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.RequestStatus;
import com.example.Customer_Support_System.entity.ServiceRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ServiceRequestRepository extends JpaRepository<ServiceRequest, Long> {

    List<ServiceRequest> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<ServiceRequest> findByStatus(RequestStatus status);

    long countByStatus(RequestStatus status);
}
