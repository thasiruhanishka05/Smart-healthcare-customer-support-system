package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.TicketUpdate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TicketUpdateRepository extends JpaRepository<TicketUpdate, Integer> {

    List<TicketUpdate> findByTicket_TicketIdOrderByCreatedAtAsc(Integer ticketId);
}
