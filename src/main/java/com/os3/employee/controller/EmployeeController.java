package com.os3.employee.controller;

import com.os3.employee.dto.EmployeeRequest;
import com.os3.employee.dto.EmployeeResponse;
import com.os3.employee.dto.PagedResponse;
import com.os3.employee.service.EmployeeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.Map;

@RestController
@RequestMapping("/api/employees")
public class EmployeeController {
    private final EmployeeService service;

    public EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @GetMapping
    public PagedResponse<EmployeeResponse> list(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) Long departmentId,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "name") String sortBy,
        @RequestParam(defaultValue = "asc") String direction
    ) {
        return service.findEmployees(q, departmentId, active, page, size, sortBy, direction);
    }

    @GetMapping(value = "/export", produces = "text/csv; charset=UTF-8")
    public ResponseEntity<byte[]> exportCsv(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) Long departmentId,
        @RequestParam(required = false) Boolean active,
        @RequestParam(defaultValue = "name") String sortBy,
        @RequestParam(defaultValue = "asc") String direction
    ) {
        byte[] csvBytes = service.exportCsv(q, departmentId, active, sortBy, direction)
            .getBytes(StandardCharsets.UTF_8);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"employees.csv\"")
            .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
            .body(csvBytes);
    }

    @GetMapping("/{id}")
    public EmployeeResponse get(@PathVariable Long id) {
        return service.getEmployee(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody EmployeeRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public EmployeeResponse setStatus(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        Boolean activeStatus = body != null ? body.get("activeStatus") : null;
        if (activeStatus == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "activeStatus is required");
        }
        return service.setActive(id, activeStatus);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
