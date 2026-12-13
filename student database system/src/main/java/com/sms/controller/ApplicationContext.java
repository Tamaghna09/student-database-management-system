package com.sms.controller;

import com.sms.dao.*;
import com.sms.database.DatabaseManager;
import com.sms.service.*;

/**
 * Dependency container wiring database, DAOs, and business services.
 */
public class ApplicationContext {
    private final DatabaseManager databaseManager;
    private final AuthService authService;
    private final DepartmentService departmentService;
    private final CourseService courseService;
    private final StudentService studentService;
    private final AttendanceService attendanceService;
    private final AcademicService academicService;
    private final DashboardService dashboardService;
    private final ReportService reportService;
    private final SampleDataService sampleDataService;

    public ApplicationContext(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
        this.databaseManager.initialize();

        AdminDao adminDao = new AdminDao(databaseManager);
        DepartmentDao departmentDao = new DepartmentDao(databaseManager);
        CourseDao courseDao = new CourseDao(databaseManager);
        StudentDao studentDao = new StudentDao(databaseManager);
        AttendanceDao attendanceDao = new AttendanceDao(databaseManager);
        ExaminationDao examinationDao = new ExaminationDao(databaseManager);
        AcademicRecordDao academicRecordDao = new AcademicRecordDao(databaseManager);
        GradingRuleDao gradingRuleDao = new GradingRuleDao(databaseManager);
        DashboardDao dashboardDao = new DashboardDao(databaseManager);
        AppSettingDao appSettingDao = new AppSettingDao(databaseManager);

        this.authService = new AuthService(adminDao);
        this.departmentService = new DepartmentService(departmentDao);
        this.courseService = new CourseService(courseDao, departmentDao);
        this.studentService = new StudentService(studentDao, departmentDao, courseDao);
        this.attendanceService = new AttendanceService(attendanceDao);
        this.academicService = new AcademicService(examinationDao, academicRecordDao, gradingRuleDao, studentDao);
        this.dashboardService = new DashboardService(dashboardDao);
        this.reportService = new ReportService(studentDao, departmentDao, attendanceDao, academicService);
        this.sampleDataService = new SampleDataService(databaseManager, appSettingDao);
    }

    public DatabaseManager getDatabaseManager() { return databaseManager; }
    public AuthService getAuthService() { return authService; }
    public DepartmentService getDepartmentService() { return departmentService; }
    public CourseService getCourseService() { return courseService; }
    public StudentService getStudentService() { return studentService; }
    public AttendanceService getAttendanceService() { return attendanceService; }
    public AcademicService getAcademicService() { return academicService; }
    public DashboardService getDashboardService() { return dashboardService; }
    public ReportService getReportService() { return reportService; }
    public SampleDataService getSampleDataService() { return sampleDataService; }
}
