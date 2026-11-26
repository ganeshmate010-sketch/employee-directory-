package com.os3.employee.repository;

import com.os3.employee.entity.Department;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class DepartmentRepository {
    private static final RowMapper<Department> DEPARTMENT_MAPPER = (rs, rowNum) -> new Department(
        rs.getLong("id"),
        rs.getString("department_name"),
        rs.getString("description")
    );

    private final JdbcTemplate jdbcTemplate;

    public DepartmentRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Department> findAll() {
        String sql = "SELECT id, department_name, description FROM departments ORDER BY department_name ASC";
        return jdbcTemplate.query(sql, DEPARTMENT_MAPPER);
    }

    public Optional<Department> findById(Long id) {
        String sql = "SELECT id, department_name, description FROM departments WHERE id = ?";
        List<Department> results = jdbcTemplate.query(sql, DEPARTMENT_MAPPER, id);
        return results.stream().findFirst();
    }

    public boolean existsById(Long id) {
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM departments WHERE id = ?",
            Integer.class,
            id
        );
        return count != null && count > 0;
    }

    public long count() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM departments", Long.class);
        return count != null ? count : 0L;
    }
}
