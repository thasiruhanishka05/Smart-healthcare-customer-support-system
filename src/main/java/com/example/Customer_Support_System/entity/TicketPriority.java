package com.example.Customer_Support_System.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "ticket_priority")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class TicketPriority {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "priority_id")
    private Integer priorityId;

    @Column(name = "level_name", nullable = false, unique = true, length = 50)
    private String levelName;   // e.g. Low, Medium, High, Critical

    @Column(name = "sla_hours", nullable = false)
    private Integer slaHours;   // target resolution time, in hours
}