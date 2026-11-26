package com.os3.employee.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record EmployeeResponse(
    Long id,
    String name,
    String email,
    String jobTitle,
    Long departmentId,
    String departmentName,
    LocalDate joiningDate,
    boolean activeStatus,
    LocalDateTime createdAt,
    LocalDateTime updatedAt
) {}
