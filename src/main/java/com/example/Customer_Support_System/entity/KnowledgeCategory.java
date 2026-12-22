package com.example.Customer_Support_System.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "knowledge_category")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "category_id")
    private Integer categoryId;

    @Column(name = "name", nullable = false, unique = true, length = 100)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    // Icon identifier (used for frontend icon selection)
    @Column(name = "icon_name", length = 50)
    private String iconName;

    @Column(name = "sort_order")
    private Integer sortOrder = 0;
}
