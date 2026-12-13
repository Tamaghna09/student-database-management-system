package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.AcademicRecord;
import com.sms.util.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for subject-wise academic records.
 */
public class AcademicRecordDao {
    private final DatabaseManager dbManager;

    public AcademicRecordDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<AcademicRecord> findByFilters(Long examinationId, Long studentId, Long departmentId) {
        StringBuilder sql = new StringBuilder("""
                SELECT ar.id, ar.examination_id, e.name AS exam_name, e.academic_year,
                       ar.student_id, s.roll_number, s.full_name AS student_name, d.name AS dept_name,
                       ar.subject_name, ar.marks_obtained, ar.max_marks, ar.percentage, ar.grade,
                       ar.remarks, ar.is_sample, ar.recorded_at
                FROM academic_records ar
                INNER JOIN examinations e ON ar.examination_id = e.id
                INNER JOIN students s ON ar.student_id = s.id
                INNER JOIN departments d ON s.department_id = d.id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (examinationId != null) {
            sql.append(" AND ar.examination_id = ? ");
            params.add(examinationId);
        }
        if (studentId != null) {
            sql.append(" AND ar.student_id = ? ");
            params.add(studentId);
        }
        if (departmentId != null) {
            sql.append(" AND s.department_id = ? ");
            params.add(departmentId);
        }
        sql.append(" ORDER BY e.exam_date DESC, s.roll_number ASC, ar.subject_name ASC ");

        List<AcademicRecord> list = new ArrayList<>();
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
            throw new DatabaseException("Failed to load academic records.", e);
        }
    }

    public void upsertRecord(AcademicRecord record) {
        String sql = """
                INSERT INTO academic_records
                    (examination_id, student_id, subject_name, marks_obtained, max_marks, percentage, grade, remarks, is_sample, recorded_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0, datetime('now'))
                ON CONFLICT(examination_id, student_id, subject_name) DO UPDATE SET
                    marks_obtained = excluded.marks_obtained,
                    max_marks = excluded.max_marks,
                    percentage = excluded.percentage,
                    grade = excluded.grade,
                    remarks = excluded.remarks,
                    is_sample = 0,
                    recorded_at = datetime('now')
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, record.getExaminationId());
            ps.setLong(2, record.getStudentId());
            ps.setString(3, record.getSubjectName());
            ps.setDouble(4, record.getMarksObtained());
            ps.setDouble(5, record.getMaxMarks());
            ps.setDouble(6, record.getPercentage());
            ps.setString(7, record.getGrade());
            ps.setString(8, record.getRemarks());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save academic record.", e);
        }
    }

    public void delete(long recordId) {
        String sql = "DELETE FROM academic_records WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, recordId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete academic record.", e);
        }
    }

    private AcademicRecord mapRow(ResultSet rs) throws SQLException {
        AcademicRecord r = new AcademicRecord();
        r.setId(rs.getLong("id"));
        r.setExaminationId(rs.getLong("examination_id"));
        r.setExaminationName(rs.getString("exam_name"));
        r.setAcademicYear(rs.getString("academic_year"));
        r.setStudentId(rs.getLong("student_id"));
        r.setRollNumber(rs.getString("roll_number"));
        r.setStudentName(rs.getString("student_name"));
        r.setDepartmentName(rs.getString("dept_name"));
        r.setSubjectName(rs.getString("subject_name"));
        r.setMarksObtained(rs.getDouble("marks_obtained"));
        r.setMaxMarks(rs.getDouble("max_marks"));
        r.setPercentage(rs.getDouble("percentage"));
        r.setGrade(rs.getString("grade"));
        r.setRemarks(rs.getString("remarks"));
        r.setSample(rs.getInt("is_sample") == 1);
        r.setRecordedAt(rs.getString("recorded_at"));
        return r;
    }
}
