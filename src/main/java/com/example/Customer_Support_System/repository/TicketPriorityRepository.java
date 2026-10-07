package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.TicketPriority;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TicketPriorityRepository extends JpaRepository<TicketPriority, Integer> {

    Optional<TicketPriority> findByLevelNameIgnoreCase(String levelName);

    Optional<TicketPriority> findByLevelName(String levelName);
}