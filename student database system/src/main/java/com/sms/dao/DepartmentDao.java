package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.Department;
import com.sms.util.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for departments.
 */
public class DepartmentDao {
    private final DatabaseManager dbManager;

    public DepartmentDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Department> findAll() {
        String sql = """
                SELECT d.id, d.code, d.name, d.head_of_department, d.description, d.is_sample, d.created_at,
                       (SELECT COUNT(*) FROM students s WHERE s.department_id = d.id) AS student_count,
                       (SELECT COUNT(*) FROM courses c WHERE c.department_id = d.id) AS course_count
                FROM departments d
                ORDER BY d.name ASC
                """;
        List<Department> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load departments.", e);
        }
    }

    public Optional<Department> findById(long id) {
        String sql = """
                SELECT d.id, d.code, d.name, d.head_of_department, d.description, d.is_sample, d.created_at,
                       (SELECT COUNT(*) FROM students s WHERE s.department_id = d.id) AS student_count,
                       (SELECT COUNT(*) FROM courses c WHERE c.department_id = d.id) AS course_count
                FROM departments d
                WHERE d.id = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch department details.", e);
        }
    }

    public boolean existsByCodeOrName(String code, String name, Long excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM departments WHERE UPPER(code) = UPPER(?) OR LOWER(name) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM departments WHERE (UPPER(code) = UPPER(?) OR LOWER(name) = LOWER(?)) AND id <> ? LIMIT 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            ps.setString(2, name);
            if (excludeId != null) {
                ps.setLong(3, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to validate department uniqueness.", e);
        }
    }

    public Department insert(Department dept) {
        String sql = "INSERT INTO departments (code, name, head_of_department, description, is_sample) VALUES (?, ?, ?, ?, 0)";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dept.getCode());
            ps.setString(2, dept.getName());
            ps.setString(3, dept.getHeadOfDepartment());
            ps.setString(4, dept.getDescription());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    dept.setId(rs.getLong(1));
                }
            }
            return dept;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create department.", e);
        }
    }

    public void update(Department dept) {
        String sql = "UPDATE departments SET code = ?, name = ?, head_of_department = ?, description = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dept.getCode());
            ps.setString(2, dept.getName());
            ps.setString(3, dept.getHeadOfDepartment());
            ps.setString(4, dept.getDescription());
            ps.setLong(5, dept.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update department.", e);
        }
    }

    public int countStudents(long departmentId) {
        String sql = "SELECT COUNT(*) FROM students WHERE department_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check department student count.", e);
        }
    }

    public int countCourses(long departmentId) {
        String sql = "SELECT COUNT(*) FROM courses WHERE department_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, departmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check department course count.", e);
        }
    }

    public void delete(long departmentId) {
        String sql = "DELETE FROM departments WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, departmentId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete department.", e);
        }
    }

    private Department mapRow(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setId(rs.getLong("id"));
        d.setCode(rs.getString("code"));
        d.setName(rs.getString("name"));
        d.setHeadOfDepartment(rs.getString("head_of_department"));
        d.setDescription(rs.getString("description"));
        d.setSample(rs.getInt("is_sample") == 1);
        d.setCreatedAt(rs.getString("created_at"));
        d.setStudentCount(rs.getInt("student_count"));
        d.setCourseCount(rs.getInt("course_count"));
        return d;
    }
}
