package com.os3.employee.controller;

import com.os3.employee.service.EmployeeService;
import com.os3.employee.repository.DepartmentRepository;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final EmployeeService employees;
    private final DepartmentRepository departments;
    public DashboardController(EmployeeService employees, DepartmentRepository departments) {
        this.employees = employees; this.departments = departments;
    }
    @GetMapping
    public Map<String, Long> summary() {
        return Map.of("totalEmployees", employees.countAll(), "activeEmployees", employees.countActive(),
            "inactiveEmployees", employees.countInactive(), "totalDepartments", departments.count());
    }
}
