package com.example.Customer_Support_System.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class KnowledgeCategoryDTO {
    private Integer categoryId;
    private String name;
    private String description;
    private String iconName;
    private Integer sortOrder;
    private Integer articleCount;
}
