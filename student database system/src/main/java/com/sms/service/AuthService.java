package com.sms.service;

import com.sms.dao.AdminDao;
import com.sms.model.Admin;
import com.sms.util.BusinessException;
import com.sms.util.PasswordHasher;
import com.sms.util.ValidationException;
import com.sms.util.ValidationUtil;

import java.util.Arrays;
import java.util.Optional;

/**
 * Handles administrator authentication, session state, and PBKDF2 password management.
 */
public class AuthService {
    private final AdminDao adminDao;
    private Admin authenticatedAdmin;

    public AuthService(AdminDao adminDao) {
        this.adminDao = adminDao;
    }

    public synchronized Admin login(String username, char[] password) {
        String cleanUser = ValidationUtil.requireNonBlank(username, "Username");
        if (password == null || password.length == 0) {
            throw new ValidationException("Password is required.");
        }

        Optional<Admin> found = adminDao.findByUsername(cleanUser);
        if (found.isEmpty()) {
            throw new BusinessException("Invalid username or password.");
        }

        Admin admin = found.get();
        boolean valid = PasswordHasher.verifyPassword(password, admin.getPasswordSalt(), admin.getPasswordHash());
        if (!valid) {
            throw new BusinessException("Invalid username or password.");
        }

        adminDao.updateLastLogin(admin.getId());
        this.authenticatedAdmin = adminDao.findById(admin.getId()).orElse(admin);
        return this.authenticatedAdmin;
    }

    public synchronized void logout() {
        this.authenticatedAdmin = null;
    }

    public synchronized boolean isAuthenticated() {
        return authenticatedAdmin != null;
    }

    public synchronized Admin getAuthenticatedAdmin() {
        if (authenticatedAdmin == null) {
            throw new BusinessException("Unauthorized access: Please sign in as administrator.");
        }
        return authenticatedAdmin;
    }

    public synchronized boolean isInitialSetupPending() {
        return adminDao.findByUsername("admin")
                .map(Admin::isMustChangePassword)
                .orElse(false);
    }

    public synchronized void changePassword(long adminId, char[] currentPassword, char[] newPassword, char[] confirmPassword) {
        if (currentPassword == null || currentPassword.length == 0) {
            throw new ValidationException("Current password is required.");
        }
        ValidationUtil.validatePasswordStrength(newPassword);
        if (!Arrays.equals(newPassword, confirmPassword)) {
            throw new ValidationException("New password and confirmation do not match.");
        }
        if (Arrays.equals(currentPassword, newPassword)) {
            throw new ValidationException("New password must be different from your current password.");
        }

        Admin admin = adminDao.findById(adminId)
                .orElseThrow(() -> new BusinessException("Administrator account not found."));

        if (!PasswordHasher.verifyPassword(currentPassword, admin.getPasswordSalt(), admin.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect.");
        }

        String newSalt = PasswordHasher.generateSalt();
        String newHash = PasswordHasher.hashPassword(newPassword, newSalt);
        adminDao.updatePassword(adminId, newHash, newSalt, false);

        if (authenticatedAdmin != null && authenticatedAdmin.getId() == adminId) {
            authenticatedAdmin = adminDao.findById(adminId).orElse(authenticatedAdmin);
        }
    }

    public synchronized void updateProfile(long adminId, String fullName) {
        String cleanName = ValidationUtil.requireNonBlank(fullName, "Full name");
        adminDao.updateProfile(adminId, cleanName);
        if (authenticatedAdmin != null && authenticatedAdmin.getId() == adminId) {
            authenticatedAdmin.setFullName(cleanName);
        }
    }
}
