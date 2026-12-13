package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.Examination;
import com.sms.util.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Data Access Object for examinations.
 */
public class ExaminationDao {
    private final DatabaseManager dbManager;

    public ExaminationDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<Examination> findAll() {
        String sql = """
                SELECT e.id, e.name, e.academic_year, e.exam_date, e.department_id,
                       COALESCE(d.name, 'All Departments') AS dept_name,
                       e.max_marks_per_subject, e.description, e.is_sample, e.created_at
                FROM examinations e
                LEFT JOIN departments d ON e.department_id = d.id
                ORDER BY e.exam_date DESC, e.id DESC
                """;
        List<Examination> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load examinations.", e);
        }
    }

    public Optional<Examination> findById(long id) {
        String sql = """
                SELECT e.id, e.name, e.academic_year, e.exam_date, e.department_id,
                       COALESCE(d.name, 'All Departments') AS dept_name,
                       e.max_marks_per_subject, e.description, e.is_sample, e.created_at
                FROM examinations e
                LEFT JOIN departments d ON e.department_id = d.id
                WHERE e.id = ?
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
            throw new DatabaseException("Failed to load examination details.", e);
        }
    }

    public boolean existsByNameAndYear(String name, String academicYear, Long excludeId) {
        String sql = excludeId == null
                ? "SELECT 1 FROM examinations WHERE LOWER(name) = LOWER(?) AND academic_year = ? LIMIT 1"
                : "SELECT 1 FROM examinations WHERE LOWER(name) = LOWER(?) AND academic_year = ? AND id <> ? LIMIT 1";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setString(2, academicYear);
            if (excludeId != null) {
                ps.setLong(3, excludeId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to validate examination uniqueness.", e);
        }
    }

    public Examination insert(Examination exam) {
        String sql = """
                INSERT INTO examinations (name, academic_year, exam_date, department_id, max_marks_per_subject, description, is_sample)
                VALUES (?, ?, ?, ?, ?, ?, 0)
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, exam.getName());
            ps.setString(2, exam.getAcademicYear());
            ps.setString(3, exam.getExamDate());
            if (exam.getDepartmentId() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setLong(4, exam.getDepartmentId());
            }
            ps.setDouble(5, exam.getMaxMarksPerSubject());
            ps.setString(6, exam.getDescription());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    exam.setId(rs.getLong(1));
                }
            }
            return exam;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to create examination.", e);
        }
    }

    public void delete(long examinationId) {
        String sql = "DELETE FROM examinations WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, examinationId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete examination.", e);
        }
    }

    private Examination mapRow(ResultSet rs) throws SQLException {
        Examination e = new Examination();
        e.setId(rs.getLong("id"));
        e.setName(rs.getString("name"));
        e.setAcademicYear(rs.getString("academic_year"));
        e.setExamDate(rs.getString("exam_date"));
        long deptVal = rs.getLong("department_id");
        e.setDepartmentId(rs.wasNull() ? null : deptVal);
        e.setDepartmentName(rs.getString("dept_name"));
        e.setMaxMarksPerSubject(rs.getDouble("max_marks_per_subject"));
        e.setDescription(rs.getString("description"));
        e.setSample(rs.getInt("is_sample") == 1);
        e.setCreatedAt(rs.getString("created_at"));
        return e;
    }
}
