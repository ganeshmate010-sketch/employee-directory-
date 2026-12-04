package com.os3.employee.repository;

import com.os3.employee.dto.PagedResponse;
import com.os3.employee.entity.Employee;
import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class EmployeeRepository {
    private static final String BASE_SELECT = """
        SELECT e.id, e.name, e.email, e.job_title, e.department_id,
               d.department_name, e.joining_date, e.active_status,
               e.created_at, e.updated_at
        FROM employees e
        INNER JOIN departments d ON e.department_id = d.id
        """;

    private static final Map<String, String> SORT_COLUMNS = Map.of(
        "name", "e.name",
        "email", "e.email",
        "jobTitle", "e.job_title",
        "joiningDate", "e.joining_date"
    );

    private static final RowMapper<Employee> EMPLOYEE_MAPPER = (rs, rowNum) -> {
        Employee employee = new Employee();
        employee.setId(rs.getLong("id"));
        employee.setName(rs.getString("name"));
        employee.setEmail(rs.getString("email"));
        employee.setJobTitle(rs.getString("job_title"));
        employee.setDepartmentId(rs.getLong("department_id"));
        employee.setDepartmentName(rs.getString("department_name"));
        Date joiningDate = rs.getDate("joining_date");
        employee.setJoiningDate(joiningDate != null ? joiningDate.toLocalDate() : null);
        employee.setActiveStatus(rs.getBoolean("active_status"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        employee.setCreatedAt(createdAt != null ? createdAt.toLocalDateTime() : null);
        Timestamp updatedAt = rs.getTimestamp("updated_at");
        employee.setUpdatedAt(updatedAt != null ? updatedAt.toLocalDateTime() : null);
        return employee;
    };

    private final JdbcTemplate jdbcTemplate;

    public EmployeeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    void ensureAuditColumns() {
        if (!hasColumn("created_at")) {
            jdbcTemplate.execute(
                "ALTER TABLE employees ADD COLUMN created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP"
            );
        }
        if (!hasColumn("updated_at")) {
            jdbcTemplate.execute(
                "ALTER TABLE employees ADD COLUMN updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP"
            );
        }
    }

    private boolean hasColumn(String columnName) {
        Integer count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*) FROM information_schema.COLUMNS
            WHERE TABLE_SCHEMA = DATABASE()
              AND TABLE_NAME = 'employees'
              AND COLUMN_NAME = ?
            """,
            Integer.class,
            columnName
        );
        return count != null && count > 0;
    }

    public PagedResponse<Employee> findPage(
        String q,
        Long departmentId,
        Boolean active,
        int page,
        int size,
        String sortBy,
        String direction
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        List<Object> params = new ArrayList<>();
        String where = buildWhereClause(q, departmentId, active, params);

        Long totalResult = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM employees e " + where,
            Long.class,
            params.toArray()
        );
        long total = totalResult != null ? totalResult : 0L;

        String orderBy = buildOrderBy(sortBy, direction);
        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(safeSize);
        pageParams.add((long) safePage * safeSize);

        List<Employee> rows = jdbcTemplate.query(
            BASE_SELECT + where + orderBy + " LIMIT ? OFFSET ?",
            EMPLOYEE_MAPPER,
            pageParams.toArray()
        );

        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);
        boolean first = safePage == 0;
        boolean last = totalPages == 0 || safePage >= totalPages - 1;
        return new PagedResponse<>(rows, total, totalPages, safePage, safeSize, first, last);
    }

    public List<Employee> findAllFiltered(
        String q,
        Long departmentId,
        Boolean active,
        String sortBy,
        String direction
    ) {
        List<Object> params = new ArrayList<>();
        String where = buildWhereClause(q, departmentId, active, params);
        String orderBy = buildOrderBy(sortBy, direction);
        return jdbcTemplate.query(BASE_SELECT + where + orderBy, EMPLOYEE_MAPPER, params.toArray());
    }

    public Optional<Employee> findById(Long id) {
        List<Employee> results = jdbcTemplate.query(BASE_SELECT + " WHERE e.id = ?", EMPLOYEE_MAPPER, id);
        return results.stream().findFirst();
    }

    public boolean existsByEmailIgnoreCase(String email) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM employees WHERE LOWER(email) = LOWER(?)",
            Integer.class,
            email
        );
        return count != null && count > 0;
    }

    public boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM employees WHERE LOWER(email) = LOWER(?) AND id <> ?",
            Integer.class,
            email,
            id
        );
        return count != null && count > 0;
    }

    public Employee insert(Employee employee) {
        String sql = """
            INSERT INTO employees (name, email, job_title, department_id, joining_date, active_status)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, employee.getName());
            ps.setString(2, employee.getEmail());
            ps.setString(3, employee.getJobTitle());
            ps.setLong(4, employee.getDepartmentId());
            ps.setDate(5, Date.valueOf(employee.getJoiningDate()));
            ps.setBoolean(6, employee.isActiveStatus());
            return ps;
        }, keyHolder);

        Number generatedId = keyHolder.getKey();
        if (generatedId == null) {
            throw new IllegalStateException("Failed to retrieve generated employee ID");
        }
        return findById(generatedId.longValue())
            .orElseThrow(() -> new IllegalStateException("Inserted employee could not be reloaded"));
    }

    public Employee update(Employee employee) {
        String sql = """
            UPDATE employees
            SET name = ?, email = ?, job_title = ?, department_id = ?, joining_date = ?, active_status = ?
            WHERE id = ?
            """;
        jdbcTemplate.update(
            sql,
            employee.getName(),
            employee.getEmail(),
            employee.getJobTitle(),
            employee.getDepartmentId(),
            Date.valueOf(employee.getJoiningDate()),
            employee.isActiveStatus(),
            employee.getId()
        );
        return findById(employee.getId())
            .orElseThrow(() -> new IllegalStateException("Updated employee could not be reloaded"));
    }

    public Employee updateStatus(Long id, boolean activeStatus) {
        jdbcTemplate.update("UPDATE employees SET active_status = ? WHERE id = ?", activeStatus, id);
        return findById(id)
            .orElseThrow(() -> new IllegalStateException("Updated employee could not be reloaded"));
    }

    public void deleteById(Long id) {
        jdbcTemplate.update("DELETE FROM employees WHERE id = ?", id);
    }

    public long count() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM employees", Long.class);
        return count != null ? count : 0L;
    }

    public long countByActiveStatus(boolean activeStatus) {
        Long count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM employees WHERE active_status = ?",
            Long.class,
            activeStatus
        );
        return count != null ? count : 0L;
    }

    private String buildWhereClause(String q, Long departmentId, Boolean active, List<Object> params) {
        List<String> conditions = new ArrayList<>();
        if (q != null && !q.isBlank()) {
            String term = "%" + q.trim().toLowerCase() + "%";
            conditions.add("(LOWER(e.name) LIKE ? OR LOWER(e.email) LIKE ?)");
            params.add(term);
            params.add(term);
        }
        if (departmentId != null) {
            conditions.add("e.department_id = ?");
            params.add(departmentId);
        }
        if (active != null) {
            conditions.add("e.active_status = ?");
            params.add(active);
        }
        return conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
    }

    private String buildOrderBy(String sortBy, String direction) {
        String column = SORT_COLUMNS.getOrDefault(sortBy, "e.name");
        String dir = "desc".equalsIgnoreCase(direction) ? "DESC" : "ASC";
        return " ORDER BY " + column + " " + dir + ", e.id ASC";
    }
}
