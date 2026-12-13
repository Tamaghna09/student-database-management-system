package com.sms;

import com.sms.controller.ApplicationContext;
import com.sms.dao.AttendanceDao;
import com.sms.database.DatabaseManager;
import com.sms.model.*;
import com.sms.service.ReportService.ReportType;
import com.sms.util.BusinessException;
import com.sms.util.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end integration tests covering authentication, CRUD, constraints,
 * attendance, academic grading, CSV reporting, sample data removal, and restart persistence.
 */
class StudentManagementSystemTest {
    @TempDir
    Path tempDir;

    private Path dbPath;
    private ApplicationContext context;

    @BeforeEach
    void setUp() {
        dbPath = tempDir.resolve("test_sms.db");
        context = new ApplicationContext(new DatabaseManager(dbPath.toString()));
    }

    @Test
    void testAdminAuthenticationPasswordChangeAndLogout() {
        assertTrue(context.getAuthService().isInitialSetupPending());
        assertFalse(context.getAuthService().isAuthenticated());
        assertThrows(BusinessException.class, () -> context.getAuthService().getAuthenticatedAdmin());

        // Wrong password rejected
        assertThrows(BusinessException.class, () ->
                context.getAuthService().login("admin", "WrongPass123".toCharArray()));

        // Default login succeeds and flags mustChangePassword
        Admin admin = context.getAuthService().login("admin", "Admin@123".toCharArray());
        assertNotNull(admin);
        assertTrue(admin.isMustChangePassword());
        assertTrue(context.getAuthService().isAuthenticated());

        // Weak password rejected
        assertThrows(ValidationException.class, () ->
                context.getAuthService().changePassword(admin.getId(), "Admin@123".toCharArray(), "weak".toCharArray(), "weak".toCharArray()));

        // Valid password change updates hash & clears mustChangePassword
        context.getAuthService().changePassword(admin.getId(), "Admin@123".toCharArray(), "SecurePass#99".toCharArray(), "SecurePass#99".toCharArray());
        assertFalse(context.getAuthService().isInitialSetupPending());

        // Logout clears session
        context.getAuthService().logout();
        assertFalse(context.getAuthService().isAuthenticated());

        // Old password no longer works; new password works
        assertThrows(BusinessException.class, () ->
                context.getAuthService().login("admin", "Admin@123".toCharArray()));
        Admin relogin = context.getAuthService().login("admin", "SecurePass#99".toCharArray());
        assertFalse(relogin.isMustChangePassword());
    }

    @Test
    void testStudentCrudSearchFilterAndValidation() {
        List<Department> depts = context.getDepartmentService().getAllDepartments();
        assertFalse(depts.isEmpty());
        Department cse = depts.stream().filter(d -> "CSE".equals(d.getCode())).findFirst().orElseThrow();
        List<Course> cseCourses = context.getCourseService().getCourses(cse.getId());
        assertFalse(cseCourses.isEmpty());
        Course course = cseCourses.get(0);

        Student s = new Student();
        s.setFullName("Riya Kulkarni");
        s.setRollNumber("CSE2026999");
        s.setEmail("riya.kulkarni@northbridge.edu");
        s.setPhone("+91-9988776655");
        s.setGender("Female");
        s.setDateOfBirth("2005-05-10");
        s.setDepartmentId(cse.getId());
        s.setCourseId(course.getId());
        s.setAcademicYear("2026-2027");
        s.setAdmissionDate("2026-08-10");
        s.setAddress("44 College Road");
        s.setStatus("ACTIVE");

        Student saved = context.getStudentService().saveStudent(s);
        assertTrue(saved.getId() > 0);

        // Duplicate roll number prevented
        Student dupRoll = new Student();
        dupRoll.setFullName("Another Student");
        dupRoll.setRollNumber("CSE2026999");
        dupRoll.setEmail("unique@northbridge.edu");
        dupRoll.setPhone("9876543210");
        dupRoll.setGender("Male");
        dupRoll.setDateOfBirth("2005-01-01");
        dupRoll.setDepartmentId(cse.getId());
        dupRoll.setCourseId(course.getId());
        dupRoll.setAcademicYear("2026-2027");
        dupRoll.setAdmissionDate("2026-08-10");
        dupRoll.setAddress("123 Street");
        assertThrows(BusinessException.class, () -> context.getStudentService().saveStudent(dupRoll));

        // Invalid email prevented
        dupRoll.setRollNumber("CSE2026998");
        dupRoll.setEmail("not-an-email");
        assertThrows(ValidationException.class, () -> context.getStudentService().saveStudent(dupRoll));

        // Search by name / roll / email + filter by dept and year
        List<Student> found = context.getStudentService().searchStudents("CSE2026999", cse.getId(), "2026-2027");
        assertEquals(1, found.size());
        assertEquals("Riya Kulkarni", found.get(0).getFullName());

        // Update student
        saved.setPhone("+91-9111222333");
        Student updated = context.getStudentService().saveStudent(saved);
        assertEquals("+91-9111222333", updated.getPhone());

        // Delete student
        context.getStudentService().deleteStudent(saved.getId());
        assertTrue(context.getStudentService().getStudentById(saved.getId()).isEmpty());
    }

    @Test
    void testDepartmentAndCourseProtectionRules() {
        Department newDept = new Department();
        newDept.setCode("BIO");
        newDept.setName("Biotechnology");
        newDept.setHeadOfDepartment("Dr. Jane Foster");
        Department savedDept = context.getDepartmentService().saveDepartment(newDept);

        Course newCourse = new Course();
        newCourse.setCode("BSC-BIO");
        newCourse.setName("B.Sc Biotechnology");
        newCourse.setDepartmentId(savedDept.getId());
        newCourse.setDurationYears(3);
        newCourse.setCredits(120);
        Course savedCourse = context.getCourseService().saveCourse(newCourse);

        // Department with a linked course cannot be deleted
        assertThrows(BusinessException.class, () -> context.getDepartmentService().deleteDepartment(savedDept.getId()));

        // Existing department with students cannot be deleted
        Department cse = context.getDepartmentService().getAllDepartments().stream()
                .filter(d -> "CSE".equals(d.getCode())).findFirst().orElseThrow();
        assertTrue(cse.getStudentCount() > 0);
        assertThrows(BusinessException.class, () -> context.getDepartmentService().deleteDepartment(cse.getId()));

        // Clean delete after removing course
        context.getCourseService().deleteCourse(savedCourse.getId());
        context.getDepartmentService().deleteDepartment(savedDept.getId());
    }

    @Test
    void testAttendanceRecordingAndPercentageCalculation() {
        context.getSampleDataService().removeSampleData();

        Department d = new Department();
        d.setCode("IT");
        d.setName("Information Technology");
        d = context.getDepartmentService().saveDepartment(d);

        Course c = new Course();
        c.setCode("BIT");
        c.setName("B.Tech IT");
        c.setDepartmentId(d.getId());
        c.setDurationYears(4);
        c.setCredits(160);
        c = context.getCourseService().saveCourse(c);

        Student s = new Student();
        s.setFullName("Karan Mehta");
        s.setRollNumber("IT2026001");
        s.setEmail("karan@northbridge.edu");
        s.setPhone("9876500001");
        s.setGender("Male");
        s.setDateOfBirth("2005-02-14");
        s.setDepartmentId(d.getId());
        s.setCourseId(c.getId());
        s.setAcademicYear("2026-2027");
        s.setAdmissionDate("2026-08-01");
        s.setAddress("10 Park Lane");
        s = context.getStudentService().saveStudent(s);

        LocalDate today = LocalDate.now();
        for (int i = 0; i < 4; i++) {
            AttendanceRecord rec = new AttendanceRecord();
            rec.setStudentId(s.getId());
            rec.setStatus(i < 3 ? "PRESENT" : "ABSENT");
            rec.setRemarks("Day " + i);
            context.getAttendanceService().saveAttendance(today.minusDays(i).toString(), List.of(rec));
        }

        List<AttendanceDao.AttendanceSummaryRow> summaries =
                context.getAttendanceService().getAttendanceSummaries(d.getId(), s.getId());
        assertEquals(1, summaries.size());
        AttendanceDao.AttendanceSummaryRow row = summaries.get(0);
        assertEquals(4, row.totalDays());
        assertEquals(3, row.presentDays());
        assertEquals(1, row.absentDays());
        assertEquals(75.0, row.attendancePercentage(), 0.01);
    }

    @Test
    void testAcademicRecordsGradingAndConfigurableRules() {
        Student student = context.getStudentService().searchStudents("", null, null).get(0);

        Examination exam = new Examination();
        exam.setName("Unit Test 1");
        exam.setAcademicYear("2026-2027");
        exam.setExamDate(LocalDate.now().toString());
        exam.setMaxMarksPerSubject(100);
        exam = context.getAcademicService().createExamination(exam);

        AcademicRecord r1 = new AcademicRecord();
        r1.setExaminationId(exam.getId());
        r1.setStudentId(student.getId());
        r1.setSubjectName("Java Programming");
        r1.setMarksObtained(92);
        r1.setMaxMarks(100);
        AcademicRecord saved1 = context.getAcademicService().saveAcademicRecord(r1);
        assertEquals(92.0, saved1.getPercentage(), 0.01);
        assertEquals("A+", saved1.getGrade());

        AcademicRecord r2 = new AcademicRecord();
        r2.setExaminationId(exam.getId());
        r2.setStudentId(student.getId());
        r2.setSubjectName("Computer Networks");
        r2.setMarksObtained(78);
        r2.setMaxMarks(100);
        context.getAcademicService().saveAcademicRecord(r2);

        List<StudentPerformanceSummary> summaries =
                context.getAcademicService().getStudentPerformanceSummaries(exam.getId(), student.getId(), null);
        assertEquals(1, summaries.size());
        StudentPerformanceSummary sum = summaries.get(0);
        assertEquals(170.0, sum.getTotalMarksObtained(), 0.01);
        assertEquals(200.0, sum.getTotalMaxMarks(), 0.01);
        assertEquals(85.0, sum.getOverallPercentage(), 0.01);
        assertEquals("A", sum.getOverallGrade());

        // Custom grading rule update
        GradingRule pass = new GradingRule();
        pass.setGradeLabel("PASS");
        pass.setMinPercentage(50.0);
        pass.setMaxPercentage(100.0);
        GradingRule fail = new GradingRule();
        fail.setGradeLabel("FAIL");
        fail.setMinPercentage(0.0);
        fail.setMaxPercentage(49.99);
        context.getAcademicService().saveGradingRules(List.of(pass, fail));
        assertEquals("PASS", context.getAcademicService().resolveGrade(65.0));
        assertEquals("FAIL", context.getAcademicService().resolveGrade(42.0));
    }

    @Test
    void testReportsCsvExportAndPersistenceAcrossRestart() throws Exception {
        for (ReportType type : ReportType.values()) {
            ReportData report = context.getReportService().generateReport(type, null, null);
            assertNotNull(report);
            assertFalse(report.getHeaders().isEmpty());
            Path csv = tempDir.resolve(type.name() + ".csv");
            context.getReportService().exportToCsv(report, csv);
            assertTrue(Files.exists(csv));
            String content = Files.readString(csv);
            assertTrue(content.contains(report.getHeaders().get(0)));
        }

        // Remove sample data, then add a real student and restart ApplicationContext on same DB
        context.getSampleDataService().removeSampleData();
        assertFalse(context.getSampleDataService().hasSampleData());

        Department d = new Department();
        d.setCode("PHY");
        d.setName("Physics");
        d = context.getDepartmentService().saveDepartment(d);

        Course c = new Course();
        c.setCode("BSC-PHY");
        c.setName("B.Sc Physics");
        c.setDepartmentId(d.getId());
        c.setDurationYears(3);
        c.setCredits(120);
        c = context.getCourseService().saveCourse(c);

        Student s = new Student();
        s.setFullName("Persisted Student");
        s.setRollNumber("PHY2026001");
        s.setEmail("persisted@northbridge.edu");
        s.setPhone("9876512345");
        s.setGender("Female");
        s.setDateOfBirth("2005-03-03");
        s.setDepartmentId(d.getId());
        s.setCourseId(c.getId());
        s.setAcademicYear("2026-2027");
        s.setAdmissionDate("2026-08-01");
        s.setAddress("Campus Dorm 2");
        context.getStudentService().saveStudent(s);

        // Simulate full application restart
        ApplicationContext restarted = new ApplicationContext(new DatabaseManager(dbPath.toString()));
        // Sample data must stay removed after restart
        assertFalse(restarted.getSampleDataService().hasSampleData());
        List<Student> all = restarted.getStudentService().searchStudents("", null, null);
        assertEquals(1, all.size());
        assertEquals("PHY2026001", all.get(0).getRollNumber());
    }
}
