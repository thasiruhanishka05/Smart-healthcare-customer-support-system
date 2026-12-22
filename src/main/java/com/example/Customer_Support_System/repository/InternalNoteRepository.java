package com.example.Customer_Support_System.repository;

import com.example.Customer_Support_System.entity.InternalNote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InternalNoteRepository extends JpaRepository<InternalNote, Integer> {

    List<InternalNote> findByTicketTicketIdOrderByCreatedAtAsc(Integer ticketId);
}
