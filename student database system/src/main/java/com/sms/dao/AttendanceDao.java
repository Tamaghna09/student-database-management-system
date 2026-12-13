package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.AttendanceRecord;
import com.sms.util.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for attendance marking, querying, and percentage calculations.
 */
public class AttendanceDao {
    private final DatabaseManager dbManager;

    public AttendanceDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public void upsertAttendanceBatch(List<AttendanceRecord> records) {
        String sql = """
                INSERT INTO attendance (student_id, attendance_date, status, remarks, is_sample, recorded_at)
                VALUES (?, ?, ?, ?, 0, datetime('now'))
                ON CONFLICT(student_id, attendance_date) DO UPDATE SET
                    status = excluded.status,
                    remarks = excluded.remarks,
                    is_sample = 0,
                    recorded_at = datetime('now')
                """;
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                for (AttendanceRecord r : records) {
                    ps.setLong(1, r.getStudentId());
                    ps.setString(2, r.getAttendanceDate());
                    ps.setString(3, r.getStatus());
                    ps.setString(4, r.getRemarks());
                    ps.addBatch();
                }
                ps.executeBatch();
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to save attendance records.", e);
        }
    }

    public List<AttendanceRecord> findByFilters(String dateFilter, Long studentIdFilter, Long departmentIdFilter) {
        StringBuilder sql = new StringBuilder("""
                SELECT a.id, a.student_id, s.roll_number, s.full_name AS student_name,
                       s.department_id, d.name AS dept_name, a.attendance_date,
                       a.status, a.remarks, a.is_sample, a.recorded_at
                FROM attendance a
                INNER JOIN students s ON a.student_id = s.id
                INNER JOIN departments d ON s.department_id = d.id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (dateFilter != null && !dateFilter.trim().isEmpty()) {
            sql.append(" AND a.attendance_date = ? ");
            params.add(dateFilter.trim());
        }
        if (studentIdFilter != null) {
            sql.append(" AND a.student_id = ? ");
            params.add(studentIdFilter);
        }
        if (departmentIdFilter != null) {
            sql.append(" AND s.department_id = ? ");
            params.add(departmentIdFilter);
        }
        sql.append(" ORDER BY a.attendance_date DESC, s.roll_number ASC ");

        List<AttendanceRecord> list = new ArrayList<>();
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
            throw new DatabaseException("Failed to load attendance records.", e);
        }
    }

    public List<AttendanceSummaryRow> getStudentAttendanceSummaries(Long departmentIdFilter, Long studentIdFilter) {
        StringBuilder sql = new StringBuilder("""
                SELECT s.id AS student_id, s.roll_number, s.full_name, d.name AS dept_name,
                       COUNT(a.id) AS total_days,
                       SUM(CASE WHEN a.status = 'PRESENT' THEN 1 ELSE 0 END) AS present_days,
                       SUM(CASE WHEN a.status = 'ABSENT' THEN 1 ELSE 0 END) AS absent_days,
                       SUM(CASE WHEN a.status = 'LEAVE' THEN 1 ELSE 0 END) AS leave_days
                FROM students s
                INNER JOIN departments d ON s.department_id = d.id
                LEFT JOIN attendance a ON a.student_id = s.id
                WHERE 1=1
                """);
        List<Object> params = new ArrayList<>();
        if (departmentIdFilter != null) {
            sql.append(" AND s.department_id = ? ");
            params.add(departmentIdFilter);
        }
        if (studentIdFilter != null) {
            sql.append(" AND s.id = ? ");
            params.add(studentIdFilter);
        }
        sql.append(" GROUP BY s.id, s.roll_number, s.full_name, d.name ORDER BY s.roll_number ASC ");

        List<AttendanceSummaryRow> result = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int total = rs.getInt("total_days");
                    int present = rs.getInt("present_days");
                    int absent = rs.getInt("absent_days");
                    int leave = rs.getInt("leave_days");
                    double pct = total == 0 ? 0.0 : Math.round((present * 10000.0) / total) / 100.0;
                    result.add(new AttendanceSummaryRow(
                            rs.getLong("student_id"),
                            rs.getString("roll_number"),
                            rs.getString("full_name"),
                            rs.getString("dept_name"),
                            total, present, absent, leave, pct
                    ));
                }
            }
            return result;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to calculate attendance summaries.", e);
        }
    }

    public void deleteRecord(long attendanceId) {
        String sql = "DELETE FROM attendance WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, attendanceId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to delete attendance record.", e);
        }
    }

    private AttendanceRecord mapRow(ResultSet rs) throws SQLException {
        AttendanceRecord r = new AttendanceRecord();
        r.setId(rs.getLong("id"));
        r.setStudentId(rs.getLong("student_id"));
        r.setRollNumber(rs.getString("roll_number"));
        r.setStudentName(rs.getString("student_name"));
        r.setDepartmentId(rs.getLong("department_id"));
        r.setDepartmentName(rs.getString("dept_name"));
        r.setAttendanceDate(rs.getString("attendance_date"));
        r.setStatus(rs.getString("status"));
        r.setRemarks(rs.getString("remarks"));
        r.setSample(rs.getInt("is_sample") == 1);
        r.setRecordedAt(rs.getString("recorded_at"));
        return r;
    }

    public record AttendanceSummaryRow(
            long studentId,
            String rollNumber,
            String studentName,
            String departmentName,
            int totalDays,
            int presentDays,
            int absentDays,
            int leaveDays,
            double attendancePercentage
    ) {}
}
