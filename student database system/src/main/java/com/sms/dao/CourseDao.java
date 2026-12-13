package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.Course;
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
 * JDBC Data Access Object for courses.
 */
public class CourseDao {
    private final DatabaseManager dbManager;

    public CourseDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Course> findAll(Long departmentIdFilter) {
        StringBuilder sql = new StringBuilder("""
                SELECT c.id, c.code, c.name, c.department_id, d.code AS dept_code, d.name AS dept_name,
                       c.duration_years, c.credits, c.description, c.is_sample, c.created_at,
                       (SELECT COUNT(*) FROM students s WHERE s.course_id = c.id) AS enrolled_students
                FROM courses c
                INNER JOIN departments d ON c.department_id = d.id
                """);
        if (departmentIdFilter != null) {
            sql.append(" WHERE c.department_id = ? ");
        }
        sql.append(" ORDER BY d.name ASC, c.name ASC ");

        List<Course> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (departmentIdFilter != null) {
                ps.setLong(1, departmentIdFilter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load courses.", e);
        }
    }

    public Optional<Course> findById(long id) {
        String sql = """
                SELECT c.id, c.code, c.name, c.department_id, d.code AS dept_code, d.name AS dept_name,
                       c.duration_years, c.credits, c.description, c.is_sample, c.created_at,
                       (SELECT COUNT(*) FROM students s WHERE s.course_id = c.id) AS enrolled_students
                FROM courses c
                INNER JOIN departments d ON c.department_id = d.id
                WHERE c.id = ?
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
            throw new DatabaseException("Failed to load course details.", e);
        }
    }

    public boolean existsByCode(String code, Long excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM courses WHERE UPPER(code) = UPPER(?) LIMIT 1"
                : "SELECT 1 FROM courses WHERE UPPER(code) = UPPER(?) AND id <> ? LIMIT 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, code);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to validate course code.", e);
        }
    }

    public Course insert(Course course) {
        String sql = """
                INSERT INTO courses (code, name, department_id, duration_years, credits, description, is_sample)
                VALUES (?, ?, ?, ?, ?, ?, 0)
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, course.getCode());
            ps.setString(2, course.getName());
            ps.setLong(3, course.getDepartmentId());
            ps.setInt(4, course.getDurationYears());
            ps.setInt(5, course.getCredits());
            ps.setString(6, course.getDescription());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    course.setId(rs.getLong(1));
                }
            }
            return course;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create course.", e);
        }
    }

    public void update(Course course) {
        String sql = """
                UPDATE courses
                SET code = ?, name = ?, department_id = ?, duration_years = ?, credits = ?, description = ?
                WHERE id = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, course.getCode());
            ps.setString(2, course.getName());
            ps.setLong(3, course.getDepartmentId());
            ps.setInt(4, course.getDurationYears());
            ps.setInt(5, course.getCredits());
            ps.setString(6, course.getDescription());
            ps.setLong(7, course.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update course.", e);
        }
    }

    public int countEnrolledStudents(long courseId) {
        String sql = "SELECT COUNT(*) FROM students WHERE course_id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, courseId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check enrolled students for course.", e);
        }
    }

    public void delete(long courseId) {
        String sql = "DELETE FROM courses WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, courseId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete course.", e);
        }
    }

    private Course mapRow(ResultSet rs) throws SQLException {
        Course c = new Course();
        c.setId(rs.getLong("id"));
        c.setCode(rs.getString("code"));
        c.setName(rs.getString("name"));
        c.setDepartmentId(rs.getLong("department_id"));
        c.setDepartmentCode(rs.getString("dept_code"));
        c.setDepartmentName(rs.getString("dept_name"));
        c.setDurationYears(rs.getInt("duration_years"));
        c.setCredits(rs.getInt("credits"));
        c.setDescription(rs.getString("description"));
        c.setSample(rs.getInt("is_sample") == 1);
        c.setCreatedAt(rs.getString("created_at"));
        c.setEnrolledStudents(rs.getInt("enrolled_students"));
        return c;
    }
}
