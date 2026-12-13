package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.Student;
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
 * JDBC Data Access Object for student records, search, and filtering.
 */
public class StudentDao {
    private final DatabaseManager dbManager;

    public StudentDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Student> search(String query, Long departmentId, String academicYear) {
        StringBuilder sql = new StringBuilder("""
                SELECT s.id, s.full_name, s.roll_number, s.email, s.phone, s.gender, s.date_of_birth,
                       s.department_id, d.code AS dept_code, d.name AS dept_name,
                       s.course_id, c.code AS course_code, c.name AS course_name,
                       s.academic_year, s.admission_date, s.address, s.status, s.is_sample, s.created_at
                FROM students s
                INNER JOIN departments d ON s.department_id = d.id
                INNER JOIN courses c ON s.course_id = c.id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();

        if (query != null && !query.trim().isEmpty()) {
            String pattern = "%" + query.trim().toLowerCase() + "%";
            sql.append(" AND (LOWER(s.full_name) LIKE ? OR LOWER(s.roll_number) LIKE ? OR LOWER(s.email) LIKE ?) ");
            params.add(pattern);
            params.add(pattern);
            params.add(pattern);
        }
        if (departmentId != null) {
            sql.append(" AND s.department_id = ? ");
            params.add(departmentId);
        }
        if (academicYear != null && !academicYear.trim().isEmpty() && !"All Years".equalsIgnoreCase(academicYear)) {
            sql.append(" AND s.academic_year = ? ");
            params.add(academicYear.trim());
        }
        sql.append(" ORDER BY s.id DESC ");

        List<Student> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to search student records.", e);
        }
    }

    public List<Student> findAllActive(Long departmentId) {
        StringBuilder sql = new StringBuilder("""
                SELECT s.id, s.full_name, s.roll_number, s.email, s.phone, s.gender, s.date_of_birth,
                       s.department_id, d.code AS dept_code, d.name AS dept_name,
                       s.course_id, c.code AS course_code, c.name AS course_name,
                       s.academic_year, s.admission_date, s.address, s.status, s.is_sample, s.created_at
                FROM students s
                INNER JOIN departments d ON s.department_id = d.id
                INNER JOIN courses c ON s.course_id = c.id
                WHERE s.status = 'ACTIVE'
                """);
        if (departmentId != null) {
            sql.append(" AND s.department_id = ? ");
        }
        sql.append(" ORDER BY s.roll_number ASC ");

        List<Student> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (departmentId != null) {
                ps.setLong(1, departmentId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load active students.", e);
        }
    }

    public Optional<Student> findById(long id) {
        String sql = """
                SELECT s.id, s.full_name, s.roll_number, s.email, s.phone, s.gender, s.date_of_birth,
                       s.department_id, d.code AS dept_code, d.name AS dept_name,
                       s.course_id, c.code AS course_code, c.name AS course_name,
                       s.academic_year, s.admission_date, s.address, s.status, s.is_sample, s.created_at
                FROM students s
                INNER JOIN departments d ON s.department_id = d.id
                INNER JOIN courses c ON s.course_id = c.id
                WHERE s.id = ?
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
            throw new DatabaseException("Failed to load student details.", e);
        }
    }

    public List<String> findDistinctAcademicYears() {
        String sql = "SELECT DISTINCT academic_year FROM students ORDER BY academic_year DESC";
        List<String> years = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                years.add(rs.getString(1));
            }
            return years;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to fetch academic years.", e);
        }
    }

    public boolean existsByRollNumber(String rollNumber, Long excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM students WHERE UPPER(roll_number) = UPPER(?) LIMIT 1"
                : "SELECT 1 FROM students WHERE UPPER(roll_number) = UPPER(?) AND id <> ? LIMIT 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, rollNumber);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to verify roll number uniqueness.", e);
        }
    }

    public boolean existsByEmail(String email, Long excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM students WHERE LOWER(email) = LOWER(?) LIMIT 1"
                : "SELECT 1 FROM students WHERE LOWER(email) = LOWER(?) AND id <> ? LIMIT 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            if (excludeId != null) {
                ps.setLong(2, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to verify email uniqueness.", e);
        }
    }

    public Student insert(Student s) {
        String sql = """
                INSERT INTO students (full_name, roll_number, email, phone, gender, date_of_birth,
                                      department_id, course_id, academic_year, admission_date, address, status, is_sample)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0)
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getFullName());
            ps.setString(2, s.getRollNumber());
            ps.setString(3, s.getEmail());
            ps.setString(4, s.getPhone());
            ps.setString(5, s.getGender());
            ps.setString(6, s.getDateOfBirth());
            ps.setLong(7, s.getDepartmentId());
            ps.setLong(8, s.getCourseId());
            ps.setString(9, s.getAcademicYear());
            ps.setString(10, s.getAdmissionDate());
            ps.setString(11, s.getAddress());
            ps.setString(12, s.getStatus());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    s.setId(rs.getLong(1));
                }
            }
            return s;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create student record.", e);
        }
    }

    public void update(Student s) {
        String sql = """
                UPDATE students
                SET full_name = ?, roll_number = ?, email = ?, phone = ?, gender = ?, date_of_birth = ?,
                    department_id = ?, course_id = ?, academic_year = ?, admission_date = ?, address = ?, status = ?
                WHERE id = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, s.getFullName());
            ps.setString(2, s.getRollNumber());
            ps.setString(3, s.getEmail());
            ps.setString(4, s.getPhone());
            ps.setString(5, s.getGender());
            ps.setString(6, s.getDateOfBirth());
            ps.setLong(7, s.getDepartmentId());
            ps.setLong(8, s.getCourseId());
            ps.setString(9, s.getAcademicYear());
            ps.setString(10, s.getAdmissionDate());
            ps.setString(11, s.getAddress());
            ps.setString(12, s.getStatus());
            ps.setLong(13, s.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update student record.", e);
        }
    }

    public void delete(long studentId) {
        String sql = "DELETE FROM students WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, studentId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete student record.", e);
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setId(rs.getLong("id"));
        s.setFullName(rs.getString("full_name"));
        s.setRollNumber(rs.getString("roll_number"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setGender(rs.getString("gender"));
        s.setDateOfBirth(rs.getString("date_of_birth"));
        s.setDepartmentId(rs.getLong("department_id"));
        s.setDepartmentCode(rs.getString("dept_code"));
        s.setDepartmentName(rs.getString("dept_name"));
        s.setCourseId(rs.getLong("course_id"));
        s.setCourseCode(rs.getString("course_code"));
        s.setCourseName(rs.getString("course_name"));
        s.setAcademicYear(rs.getString("academic_year"));
        s.setAdmissionDate(rs.getString("admission_date"));
        s.setAddress(rs.getString("address"));
        s.setStatus(rs.getString("status"));
        s.setSample(rs.getInt("is_sample") == 1);
        s.setCreatedAt(rs.getString("created_at"));
        return s;
    }
}
