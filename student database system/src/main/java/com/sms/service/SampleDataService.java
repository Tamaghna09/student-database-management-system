package com.sms.service;

import com.sms.dao.AppSettingDao;
import com.sms.database.DatabaseManager;
import com.sms.util.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages demonstration sample data lifecycle (status check, removal, and restoration)
 * while preserving administrator accounts and user-created data.
 */
public class SampleDataService {
    private final DatabaseManager dbManager;
    private final AppSettingDao settingDao;

    public SampleDataService(DatabaseManager dbManager, AppSettingDao settingDao) {
        this.dbManager = dbManager;
        this.settingDao = settingDao;
    }

    public boolean hasSampleData() {
        String sql = """
                SELECT (
                    (SELECT COUNT(*) FROM students WHERE is_sample = 1) +
                    (SELECT COUNT(*) FROM departments WHERE is_sample = 1) +
                    (SELECT COUNT(*) FROM courses WHERE is_sample = 1) +
                    (SELECT COUNT(*) FROM examinations WHERE is_sample = 1)
                ) AS sample_count
                """;
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to check sample data status.", e);
        }
    }

    /**
     * Removes sample records safely in dependency order without breaking foreign keys
     * to any non-sample records the administrator created.
     */
    public void removeSampleData() {
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate("DELETE FROM academic_records WHERE is_sample = 1");
                    stmt.executeUpdate("DELETE FROM attendance WHERE is_sample = 1");
                    stmt.executeUpdate("DELETE FROM students WHERE is_sample = 1");
                    stmt.executeUpdate("""
                            DELETE FROM examinations
                            WHERE is_sample = 1
                              AND id NOT IN (SELECT DISTINCT examination_id FROM academic_records)
                            """);
                    stmt.executeUpdate("""
                            DELETE FROM courses
                            WHERE is_sample = 1
                              AND id NOT IN (SELECT DISTINCT course_id FROM students)
                            """);
                    stmt.executeUpdate("""
                            DELETE FROM departments
                            WHERE is_sample = 1
                              AND id NOT IN (SELECT DISTINCT department_id FROM students)
                              AND id NOT IN (SELECT DISTINCT department_id FROM courses)
                            """);
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to remove sample data.", e);
        }
    }

    public void restoreSampleData() {
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                dbManager.insertSampleData(conn);
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to restore sample data.", e);
        }
    }

    public String getInstitutionName() {
        return settingDao.get("institution_name").orElse("Northbridge Institute of Technology");
    }

    public void setInstitutionName(String name) {
        if (name != null && !name.trim().isEmpty()) {
            settingDao.set("institution_name", name.trim());
        }
    }

    public int countAllRecordsForSummary() {
        String sql = "SELECT COUNT(*) FROM students";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to count student records.", e);
        }
    }
}
