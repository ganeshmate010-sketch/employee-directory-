package com.os3.employee.service;

import com.os3.employee.dto.EmployeeRequest;
import com.os3.employee.dto.EmployeeResponse;
import com.os3.employee.entity.Department;
import com.os3.employee.entity.Employee;
import com.os3.employee.repository.DepartmentRepository;
import com.os3.employee.repository.EmployeeRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class EmployeeService {
    private static final List<String> ALLOWED_SORTS = List.of("name", "email", "jobTitle", "joiningDate");

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;

    public EmployeeService(EmployeeRepository employeeRepository, DepartmentRepository departmentRepository) {
        this.employeeRepository = employeeRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public Page<EmployeeResponse> findEmployees(
        String q,
        Long departmentId,
        Boolean active,
        int page,
        int size,
        String sortBy,
        String direction
    ) {
        Sort sort = buildSort(sortBy, direction);
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort);
        Specification<Employee> spec = buildSpecification(q, departmentId, active);
        return employeeRepository.findAll(spec, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public String exportCsv(String q, Long departmentId, Boolean active, String sortBy, String direction) {
        List<Employee> employees = employeeRepository.findAll(
            buildSpecification(q, departmentId, active),
            buildSort(sortBy, direction)
        );
        StringBuilder csv = new StringBuilder("ID,Name,Email,Job Title,Department,Joining Date,Status\n");
        for (Employee e : employees) {
            csv.append(e.getId()).append(',')
                .append(escapeCsv(e.getName())).append(',')
                .append(escapeCsv(e.getEmail())).append(',')
                .append(escapeCsv(e.getJobTitle())).append(',')
                .append(escapeCsv(e.getDepartment().getDepartmentName())).append(',')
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
        return toResponse(employeeRepository.save(employee));
    }

    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = getEntity(id);
        String email = request.getEmail().trim().toLowerCase();
        if (employeeRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An employee with this email already exists");
        }
        apply(employee, request, email);
        return toResponse(employeeRepository.save(employee));
    }

    public void delete(Long id) {
        employeeRepository.delete(getEntity(id));
    }

    public EmployeeResponse setActive(Long id, boolean active) {
        Employee employee = getEntity(id);
        employee.setActiveStatus(active);
        return toResponse(employeeRepository.save(employee));
    }

    @Transactional(readOnly = true)
    public long countAll() { return employeeRepository.count(); }

    @Transactional(readOnly = true)
    public long countActive() { return employeeRepository.countByActiveStatus(true); }

    @Transactional(readOnly = true)
    public long countInactive() { return employeeRepository.countByActiveStatus(false); }

    private Sort buildSort(String sortBy, String direction) {
        String field = ALLOWED_SORTS.contains(sortBy) ? sortBy : "name";
        return "desc".equalsIgnoreCase(direction) ? Sort.by(field).descending() : Sort.by(field).ascending();
    }

    private Specification<Employee> buildSpecification(String q, Long departmentId, Boolean active) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (q != null && !q.isBlank()) {
                String term = "%" + q.trim().toLowerCase() + "%";
                predicates.add(cb.or(
                    cb.like(cb.lower(root.get("name")), term),
                    cb.like(cb.lower(root.get("email")), term)
                ));
            }
            if (departmentId != null) {
                predicates.add(cb.equal(root.get("department").get("id"), departmentId));
            }
            if (active != null) {
                predicates.add(cb.equal(root.get("activeStatus"), active));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Employee getEntity(Long id) {
        return employeeRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found"));
    }

    private void apply(Employee employee, EmployeeRequest request, String email) {
        Department department = departmentRepository.findById(request.getDepartmentId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selected department does not exist"));
        employee.setName(request.getName().trim());
        employee.setEmail(email);
        employee.setJobTitle(request.getJobTitle().trim());
        employee.setDepartment(department);
        employee.setJoiningDate(request.getJoiningDate());
        employee.setActiveStatus(request.getActiveStatus() == null || request.getActiveStatus());
    }

    private EmployeeResponse toResponse(Employee e) {
        return new EmployeeResponse(
            e.getId(),
            e.getName(),
            e.getEmail(),
            e.getJobTitle(),
            e.getDepartment().getId(),
            e.getDepartment().getDepartmentName(),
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
        // Prefix spreadsheet formula triggers so exported cells stay inert in Excel/Sheets.
        String safe = (!value.isEmpty() && "=+-@".indexOf(value.charAt(0)) >= 0) ? "'" + value : value;
        if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
            return "\"" + safe.replace("\"", "\"\"") + "\"";
        }
        return safe;
    }
}
