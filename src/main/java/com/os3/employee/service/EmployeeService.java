package com.os3.employee.service;

import com.os3.employee.dto.EmployeeRequest;
import com.os3.employee.dto.EmployeeResponse;
import com.os3.employee.dto.PagedResponse;
import com.os3.employee.entity.Employee;
import com.os3.employee.repository.DepartmentRepository;
import com.os3.employee.repository.EmployeeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional
public class EmployeeService {
    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public EmployeeService(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public PagedResponse<EmployeeResponse> findEmployees(
        String q,
        Long departmentId,
        Boolean active,
        int page,
        int size,
        String sortBy,
        String direction
    ) {
        PagedResponse<Employee> result = employeeRepository.findPage(
            q, departmentId, active, page, size, sortBy, direction
        );
        List<EmployeeResponse> items = result.content().stream().map(this::toResponse).toList();
        return new PagedResponse<>(
            items,
            result.totalElements(),
            result.totalPages(),
            result.number(),
            result.size(),
            result.first(),
            result.last()
        );
    }

    @Transactional(readOnly = true)
    public String exportCsv(String q, Long departmentId, Boolean active, String sortBy, String direction) {
        List<Employee> employees = employeeRepository.findAllFiltered(q, departmentId, active, sortBy, direction);
        StringBuilder csv = new StringBuilder("ID,Name,Email,Job Title,Department,Joining Date,Status\n");
        for (Employee e : employees) {
            csv.append(e.getId()).append(',')
                .append(escapeCsv(e.getName())).append(',')
                .append(escapeCsv(e.getEmail())).append(',')
                .append(escapeCsv(e.getJobTitle())).append(',')
                .append(escapeCsv(e.getDepartmentName())).append(',')
                .append(e.getJoiningDate()).append(',')
                .append(e.isActiveStatus() ? "Active" : "Inactive")
                .append('\n');
        }
        return csv.toString();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getEmployee(Long id) {
        return toResponse(getEntity(id));
    }

    public EmployeeResponse create(EmployeeRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An employee with this email already exists");
        }
        Employee employee = new Employee();
        apply(employee, request, email);
        return toResponse(employeeRepository.insert(employee));
    }

    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getEntity(id);
        String email = request.getEmail().trim().toLowerCase();
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An employee with this email already exists");
        }
        apply(employee, request, email);
        return toResponse(employeeRepository.update(employee));
    }

    public void delete(Long id) {
        getEntity(id);
        employeeRepository.deleteById(id);
    }

    public EmployeeResponse setActive(Long id, boolean active) {
        getEntity(id);
        return toResponse(employeeRepository.updateStatus(id, active));
    }

    @Transactional(readOnly = true)
    public long countAll() { return employeeRepository.count(); }

    @Transactional(readOnly = true)
    public long countActive() { return employeeRepository.countByActiveStatus(true); }

    @Transactional(readOnly = true)
    public long countInactive() { return employeeRepository.countByActiveStatus(false); }

    private Employee getEntity(Long id) {
        return employeeRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
    }

    private void apply(Employee employee, EmployeeRequest request, String email) {
        if (!departmentRepository.existsById(request.getDepartmentId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected department does not exist");
        }
        employee.setName(request.getName().trim());
        employee.setEmail(email);
        employee.setJobTitle(request.getJobTitle().trim());
        employee.setDepartmentId(request.getDepartmentId());
        employee.setJoiningDate(request.getJoiningDate());
        employee.setActiveStatus(request.getActiveStatus() == null || request.getActiveStatus());
    }

    private EmployeeResponse toResponse(Employee e) {
        return new EmployeeResponse(
            e.getId(),
            e.getName(),
            e.getEmail(),
            e.getJobTitle(),
            e.getDepartmentId(),
            e.getDepartmentName(),
            e.getJoiningDate(),
            e.isActiveStatus(),
            e.getCreatedAt(),
            e.getUpdatedAt()
        );
    }

    private String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        String safe = (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) ? "'" + value : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
