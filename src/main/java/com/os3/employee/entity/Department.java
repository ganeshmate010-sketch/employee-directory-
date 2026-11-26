package com.os3.employee.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "departments")
public class Department {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "department_name", nullable = false, unique = true, length = 80)
    private String departmentName;

    @Column(length = 255)
    private String description;

    public Department() {}
    public Department(String departmentName, String description) {
        this.departmentName = departmentName;
        this.description = description;
    }
    public Long getId() { return id; }
    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
