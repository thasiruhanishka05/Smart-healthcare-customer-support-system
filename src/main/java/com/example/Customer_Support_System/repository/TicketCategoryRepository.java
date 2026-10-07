package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.TicketCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TicketCategoryRepository extends JpaRepository<TicketCategory, Integer> {

    Optional<TicketCategory> findByNameIgnoreCase(String name);

    Optional<TicketCategory> findByName(String name);
}