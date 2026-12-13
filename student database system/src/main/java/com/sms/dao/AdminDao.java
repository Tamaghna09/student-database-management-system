package com.sms.dao;

import com.sms.database.DatabaseManager;
import com.sms.model.Admin;
import com.sms.util.DatabaseException;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * JDBC Data Access Object for administrator accounts.
 */
public class AdminDao {
    private final DatabaseManager dbManager;

    public AdminDao(DatabaseManager dbManager) {
        this.dbManager = dbManager;
    }

    public Optional<Admin> findByUsername(String username) {
        String sql = """
                SELECT id, username, full_name, password_hash, password_salt,
                       must_change_password, created_at, last_login_at
                FROM admins
                WHERE username = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DatabaseException("Error querying administrator account.", e);
        }
    }

    public Optional<Admin> findById(long id) {
        String sql = """
                SELECT id, username, full_name, password_hash, password_salt,
                       must_change_password, created_at, last_login_at
                FROM admins
                WHERE id = ?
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
            throw new DatabaseException("Error querying administrator by ID.", e);
        }
    }

    public void updatePassword(long adminId, String newHash, String newSalt, boolean mustChangePassword) {
        String sql = """
                UPDATE admins
                SET password_hash = ?, password_salt = ?, must_change_password = ?
                WHERE id = ?
                """;
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newHash);
            ps.setString(2, newSalt);
            ps.setInt(3, mustChangePassword ? 1 : 0);
            ps.setLong(4, adminId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error updating administrator password.", e);
        }
    }

    public void updateLastLogin(long adminId) {
        String sql = "UPDATE admins SET last_login_at = datetime('now') WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, adminId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error recording administrator login timestamp.", e);
        }
    }

    public void updateProfile(long adminId, String fullName) {
        String sql = "UPDATE admins SET full_name = ? WHERE id = ?";
        try (Connection conn = dbManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setLong(2, adminId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DatabaseException("Error updating administrator profile.", e);
        }
    }

    private Admin mapRow(ResultSet rs) throws SQLException {
        Admin admin = new Admin();
        admin.setId(rs.getLong("id"));
        admin.setUsername(rs.getString("username"));
        admin.setFullName(rs.getString("full_name"));
        admin.setPasswordHash(rs.getString("password_hash"));
        admin.setPasswordSalt(rs.getString("password_salt"));
        admin.setMustChangePassword(rs.getInt("must_change_password") == 1);
        admin.setCreatedAt(rs.getString("created_at"));
        admin.setLastLoginAt(rs.getString("last_login_at"));
        return admin;
    }
}
