package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TicketStatusRepository extends JpaRepository<TicketStatus, Integer> {

    Optional<TicketStatus> findByStatusNameIgnoreCase(String statusName);

    Optional<TicketStatus> findByStatusName(String statusName);
}