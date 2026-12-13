package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.DashboardStats;
import com.sms.model.Student;
import com.sms.util.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * JDBC Data Access Object for Dashboard KPIs, chart aggregates, and recent students.
 */
public class DashboardDao {
    private final DatabaseManager dbManager;

    public DashboardDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public DashboardStats loadDashboardStats() {
        DashboardStats stats = new DashboardStats();
        try (Connection conn = dbManager.getConnection()) {
            stats.setTotalStudents(queryInt(conn, "SELECT COUNT(*) FROM students"));
            stats.setActiveStudents(queryInt(conn, "SELECT COUNT(*) FROM students WHERE status = 'ACTIVE'"));
            stats.setTotalDepartments(queryInt(conn, "SELECT COUNT(*) FROM departments"));
            stats.setTotalCourses(queryInt(conn, "SELECT COUNT(*) FROM courses"));

            int present = queryInt(conn, "SELECT COUNT(*) FROM attendance WHERE status = 'PRESENT'");
            int absent = queryInt(conn, "SELECT COUNT(*) FROM attendance WHERE status = 'ABSENT'");
            int leave = queryInt(conn, "SELECT COUNT(*) FROM attendance WHERE status = 'LEAVE'");
            int totalAtt = present + absent + leave;
            stats.setPresentCount(present);
            stats.setAbsentCount(absent);
            stats.setLeaveCount(leave);
            stats.setAttendanceRate(totalAtt == 0 ? 0.0 : Math.round((present * 10000.0) / totalAtt) / 100.0);

            Map<String, Integer> byDept = new LinkedHashMap<>();
            String deptSql = """
                    SELECT d.code, COUNT(s.id) AS cnt
                    FROM departments d
                    LEFT JOIN students s ON s.department_id = d.id
                    GROUP BY d.id, d.code
                    ORDER BY cnt DESC, d.code ASC
                    """;
            try (PreparedStatement ps = conn.prepareStatement(deptSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    byDept.put(rs.getString("code"), rs.getInt("cnt"));
                }
            }
            stats.setStudentsByDepartment(byDept);

            List<Student> recent = new ArrayList<>();
            String recentSql = """
                    SELECT s.id, s.full_name, s.roll_number, s.email, s.phone, s.gender, s.date_of_birth,
                           s.department_id, d.code AS dept_code, d.name AS dept_name,
                           s.course_id, c.code AS course_code, c.name AS course_name,
                           s.academic_year, s.admission_date, s.address, s.status, s.is_sample, s.created_at
                    FROM students s
                    INNER JOIN departments d ON s.department_id = d.id
                    INNER JOIN courses c ON s.course_id = c.id
                    ORDER BY s.id DESC
                    LIMIT 6
                    """;
            try (PreparedStatement ps = conn.prepareStatement(recentSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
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
                    recent.add(s);
                }
            }
            stats.setRecentStudents(recent);
            return stats;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load dashboard statistics.", e);
        }
    }

    private int queryInt(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
