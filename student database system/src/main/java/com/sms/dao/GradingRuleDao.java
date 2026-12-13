package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.GradingRule;
import com.sms.util.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for configurable grading rules.
 */
public class GradingRuleDao {
    private final DatabaseManager dbManager;

    public GradingRuleDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public List<GradingRule> findAllOrderedDesc() {
        String sql = "SELECT id, grade_label, min_percentage, max_percentage, description FROM grading_rules ORDER BY min_percentage DESC";
        List<GradingRule> list = new ArrayList<>();
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                GradingRule rule = new GradingRule();
                rule.setId(rs.getLong("id"));
                rule.setGradeLabel(rs.getString("grade_label"));
                rule.setMinPercentage(rs.getDouble("min_percentage"));
                rule.setMaxPercentage(rs.getDouble("max_percentage"));
                rule.setDescription(rs.getString("description"));
                list.add(rule);
            }
            return list;
        } catch (SQLException e) {
            throw new DatabaseException("Failed to load grading rules.", e);
        }
    }

    public void replaceAll(List<GradingRule> rules) {
        try (Connection conn = dbManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM grading_rules")) {
                    del.executeUpdate();
                }
                String insertSql = "INSERT INTO grading_rules (grade_label, min_percentage, max_percentage, description) VALUES (?, ?, ?, ?)";
                try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                    for (GradingRule r : rules) {
                        ps.setString(1, r.getGradeLabel());
                        ps.setDouble(2, r.getMinPercentage());
                        ps.setDouble(3, r.getMaxPercentage());
                        ps.setString(4, r.getDescription());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to update grading rules.", e);
        }
    }
}
