package com.sms.model;

import java.util.List;
import java.util.Map;

/**
 * Aggregated metrics and chart datasets for the main Dashboard.
 */
public class DashboardStats {
    private int totalStudents;
    private int activeStudents;
    private int totalDepartments;
    private int totalCourses;
    private int presentCount;
    private int absentCount;
    private int leaveCount;
    private double attendanceRate;
    private Map<String, Integer> studentsByDepartment;
    private List<Student> recentStudents;

    public int getTotalStudents() { return totalStudents; }
    public void setTotalStudents(int totalStudents) { this.totalStudents = totalStudents; }

    public int getActiveStudents() { return activeStudents; }
    public void setActiveStudents(int activeStudents) { this.activeStudents = activeStudents; }

    public int getTotalDepartments() { return totalDepartments; }
    public void setTotalDepartments(int totalDepartments) { this.totalDepartments = totalDepartments; }

    public int getTotalCourses() { return totalCourses; }
    public void setTotalCourses(int totalCourses) { this.totalCourses = totalCourses; }

    public int getPresentCount() { return presentCount; }
    public void setPresentCount(int presentCount) { this.presentCount = presentCount; }

    public int getAbsentCount() { return absentCount; }
    public void setAbsentCount(int absentCount) { this.absentCount = absentCount; }

    public int getLeaveCount() { return leaveCount; }
    public void setLeaveCount(int leaveCount) { this.leaveCount = leaveCount; }

    public double getAttendanceRate() { return attendanceRate; }
    public void setAttendanceRate(double attendanceRate) { this.attendanceRate = attendanceRate; }

    public Map<String, Integer> getStudentsByDepartment() { return studentsByDepartment; }
    public void setStudentsByDepartment(Map<String, Integer> studentsByDepartment) { this.studentsByDepartment = studentsByDepartment; }

    public List<Student> getRecentStudents() { return recentStudents; }
    public void setRecentStudents(List<Student> recentStudents) { this.recentStudents = recentStudents; }
}
