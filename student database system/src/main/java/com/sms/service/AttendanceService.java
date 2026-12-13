package com.sms.service;

import com.sms.dao.AttendanceDao;
import com.sms.model.AttendanceRecord;
import com.sms.util.ValidationException;
import com.sms.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Business logic for recording attendance, filtering logs, and computing attendance percentages.
 */
public class AttendanceService {
    private static final Set<String> VALID_STATUSES = Set.of("PRESENT", "ABSENT", "LEAVE");
    private final AttendanceDao attendanceDao;

    public AttendanceService(AttendanceDao attendanceDao) {
        this.attendanceDao = attendanceDao;
    }

    public void saveAttendance(String dateStr, List<AttendanceRecord> records) {
        LocalDate date = ValidationUtil.requireValidDate(dateStr, "Attendance date");
        if (records == null || records.isEmpty()) {
            throw new ValidationException("No attendance records selected to save.");
        }
        for (AttendanceRecord r : records) {
            if (r.getStudentId() <= 0) {
                throw new ValidationException("Invalid student reference in attendance list.");
            }
            String status = r.getStatus() == null ? "" : r.getStatus().trim().toUpperCase();
            if (!VALID_STATUSES.contains(status)) {
                throw new ValidationException("Attendance status must be PRESENT, ABSENT, or LEAVE.");
            }
            r.setAttendanceDate(date.toString());
            r.setStatus(status);
            r.setRemarks(r.getRemarks() == null ? "" : r.getRemarks().trim());
        }
        attendanceDao.upsertAttendanceBatch(records);
    }

    public List<AttendanceRecord> getAttendanceRecords(String dateFilter, Long studentId, Long departmentId) {
        if (dateFilter != null && !dateFilter.trim().isEmpty()) {
            ValidationUtil.requireValidDate(dateFilter.trim(), "Filter date");
        }
        return attendanceDao.findByFilters(dateFilter, studentId, departmentId);
    }

    public List<AttendanceDao.AttendanceSummaryRow> getAttendanceSummaries(Long departmentId, Long studentId) {
        return attendanceDao.getStudentAttendanceSummaries(departmentId, studentId);
    }

    public void deleteRecord(long attendanceId) {
        attendanceDao.deleteRecord(attendanceId);
    }
}
