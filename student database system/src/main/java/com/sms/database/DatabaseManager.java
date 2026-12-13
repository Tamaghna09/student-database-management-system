package com.sms.database;

import com.sms.util.DatabaseException;
import com.sms.util.PasswordHasher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;

/**
 * Manages SQLite JDBC connections, schema initialization, default admin setup,
 * grading rules, and demonstration sample data.
 */
public class DatabaseManager {
    public static final String DEFAULT_DB_PATH = "data/sms.db";
    public static final String DEFAULT_ADMIN_USERNAME = "admin";
    public static final String DEFAULT_ADMIN_PASSWORD = "Admin@123";

    private static DatabaseManager instance;

    private final String jdbcUrl;
    private final Path dbFilePath;
    private boolean initialized = false;

    public DatabaseManager(String dbPath) {
        this.dbFilePath = Paths.get(dbPath).toAbsolutePath();
        this.jdbcUrl = "jdbc:sqlite:" + this.dbFilePath;
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager(DEFAULT_DB_PATH);
        }
        return instance;
    }

    public static synchronized void setInstanceForTesting(DatabaseManager customManager) {
        instance = customManager;
    }

    public Path getDbFilePath() {
        return dbFilePath;
    }

    public Connection getConnection() throws SQLException {
        ensureParentDirectory();
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
            stmt.execute("PRAGMA busy_timeout = 5000");
        }
        return conn;
    }

    public synchronized void initialize() {
        if (initialized) {
            return;
        }
        ensureParentDirectory();
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                createTables(conn);
                createIndexes(conn);
                seedDefaultAdmin(conn);
                seedDefaultGradingRules(conn);
                seedDefaultSettings(conn);
                seedInitialSampleDataIfFirstLaunch(conn);
                conn.commit();
                initialized = true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            } finally {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DatabaseException("Failed to initialize SQLite database: " + e.getMessage(), e);
        }
    }

    private void ensureParentDirectory() {
        Path parent = dbFilePath.getParent();
        if (parent != null && !Files.exists(parent)) {
            try {
                Files.createDirectories(parent);
            } catch (IOException e) {
                throw new DatabaseException("Unable to create database directory: " + parent, e);
            }
        }
    }

    private void createTables(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS admins (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        username TEXT NOT NULL UNIQUE,
                        full_name TEXT NOT NULL,
                        password_hash TEXT NOT NULL,
                        password_salt TEXT NOT NULL,
                        must_change_password INTEGER NOT NULL DEFAULT 1 CHECK (must_change_password IN (0, 1)),
                        created_at TEXT NOT NULL DEFAULT (datetime('now')),
                        last_login_at TEXT
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS departments (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        code TEXT NOT NULL UNIQUE,
                        name TEXT NOT NULL UNIQUE,
                        head_of_department TEXT,
                        description TEXT,
                        is_sample INTEGER NOT NULL DEFAULT 0 CHECK (is_sample IN (0, 1)),
                        created_at TEXT NOT NULL DEFAULT (datetime('now'))
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS courses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        code TEXT NOT NULL UNIQUE,
                        name TEXT NOT NULL,
                        department_id INTEGER NOT NULL,
                        duration_years INTEGER NOT NULL DEFAULT 4 CHECK (duration_years > 0 AND duration_years <= 10),
                        credits INTEGER NOT NULL DEFAULT 120 CHECK (credits > 0),
                        description TEXT,
                        is_sample INTEGER NOT NULL DEFAULT 0 CHECK (is_sample IN (0, 1)),
                        created_at TEXT NOT NULL DEFAULT (datetime('now')),
                        FOREIGN KEY (department_id) REFERENCES departments(id) ON UPDATE CASCADE ON DELETE RESTRICT
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS students (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        full_name TEXT NOT NULL,
                        roll_number TEXT NOT NULL UNIQUE,
                        email TEXT NOT NULL UNIQUE,
                        phone TEXT NOT NULL,
                        gender TEXT NOT NULL CHECK (gender IN ('Male', 'Female', 'Other')),
                        date_of_birth TEXT NOT NULL,
                        department_id INTEGER NOT NULL,
                        course_id INTEGER NOT NULL,
                        academic_year TEXT NOT NULL,
                        admission_date TEXT NOT NULL,
                        address TEXT NOT NULL,
                        status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE', 'GRADUATED')),
                        is_sample INTEGER NOT NULL DEFAULT 0 CHECK (is_sample IN (0, 1)),
                        created_at TEXT NOT NULL DEFAULT (datetime('now')),
                        FOREIGN KEY (department_id) REFERENCES departments(id) ON UPDATE CASCADE ON DELETE RESTRICT,
                        FOREIGN KEY (course_id) REFERENCES courses(id) ON UPDATE CASCADE ON DELETE RESTRICT
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS attendance (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        student_id INTEGER NOT NULL,
                        attendance_date TEXT NOT NULL,
                        status TEXT NOT NULL CHECK (status IN ('PRESENT', 'ABSENT', 'LEAVE')),
                        remarks TEXT,
                        is_sample INTEGER NOT NULL DEFAULT 0 CHECK (is_sample IN (0, 1)),
                        recorded_at TEXT NOT NULL DEFAULT (datetime('now')),
                        UNIQUE (student_id, attendance_date),
                        FOREIGN KEY (student_id) REFERENCES students(id) ON UPDATE CASCADE ON DELETE CASCADE
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS examinations (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        academic_year TEXT NOT NULL,
                        exam_date TEXT NOT NULL,
                        department_id INTEGER,
                        max_marks_per_subject REAL NOT NULL DEFAULT 100.0 CHECK (max_marks_per_subject > 0),
                        description TEXT,
                        is_sample INTEGER NOT NULL DEFAULT 0 CHECK (is_sample IN (0, 1)),
                        created_at TEXT NOT NULL DEFAULT (datetime('now')),
                        UNIQUE (name, academic_year),
                        FOREIGN KEY (department_id) REFERENCES departments(id) ON UPDATE CASCADE ON DELETE SET NULL
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS academic_records (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        examination_id INTEGER NOT NULL,
                        student_id INTEGER NOT NULL,
                        subject_name TEXT NOT NULL,
                        marks_obtained REAL NOT NULL CHECK (marks_obtained >= 0),
                        max_marks REAL NOT NULL CHECK (max_marks > 0),
                        percentage REAL NOT NULL CHECK (percentage >= 0 AND percentage <= 100),
                        grade TEXT NOT NULL,
                        remarks TEXT,
                        is_sample INTEGER NOT NULL DEFAULT 0 CHECK (is_sample IN (0, 1)),
                        recorded_at TEXT NOT NULL DEFAULT (datetime('now')),
                        CHECK (marks_obtained <= max_marks),
                        UNIQUE (examination_id, student_id, subject_name),
                        FOREIGN KEY (examination_id) REFERENCES examinations(id) ON UPDATE CASCADE ON DELETE CASCADE,
                        FOREIGN KEY (student_id) REFERENCES students(id) ON UPDATE CASCADE ON DELETE CASCADE
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS grading_rules (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        grade_label TEXT NOT NULL UNIQUE,
                        min_percentage REAL NOT NULL CHECK (min_percentage >= 0 AND min_percentage <= 100),
                        max_percentage REAL NOT NULL CHECK (max_percentage >= 0 AND max_percentage <= 100),
                        description TEXT,
                        CHECK (min_percentage <= max_percentage)
                    )
                    """);

            stmt.execute("""
                    CREATE TABLE IF NOT EXISTS app_settings (
                        setting_key TEXT PRIMARY KEY,
                        setting_value TEXT NOT NULL
                    )
                    """);
        }
    }

    private void createIndexes(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_students_dept ON students(department_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_students_course ON students(course_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_students_year ON students(academic_year)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_students_name ON students(full_name)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_attendance_date ON attendance(attendance_date)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_attendance_student ON attendance(student_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_records_exam ON academic_records(examination_id)");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_records_student ON academic_records(student_id)");
        }
    }

    private void seedDefaultAdmin(Connection conn) throws SQLException {
        String countSql = "SELECT COUNT(*) FROM admins";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(countSql)) {
            if (rs.next() && rs.getInt(1) == 0) {
                String salt = PasswordHasher.generateSalt();
                String hash = PasswordHasher.hashPassword(DEFAULT_ADMIN_PASSWORD.toCharArray(), salt);
                String insert = """
                        INSERT INTO admins (username, full_name, password_hash, password_salt, must_change_password)
                        VALUES (?, ?, ?, ?, 1)
                        """;
                try (PreparedStatement ps = conn.prepareStatement(insert)) {
                    ps.setString(1, DEFAULT_ADMIN_USERNAME);
                    ps.setString(2, "System Administrator");
                    ps.setString(3, hash);
                    ps.setString(4, salt);
                    ps.executeUpdate();
                }
            }
        }
    }

    private void seedDefaultGradingRules(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT COUNT(*) FROM grading_rules")) {
            if (rs.next() && rs.getInt(1) == 0) {
                String sql = "INSERT INTO grading_rules (grade_label, min_percentage, max_percentage, description) VALUES (?, ?, ?, ?)";
                Object[][] defaults = {
                        {"A+", 90.0, 100.0, "Outstanding"},
                        {"A", 80.0, 89.99, "Excellent"},
                        {"B+", 70.0, 79.99, "Very Good"},
                        {"B", 60.0, 69.99, "Good"},
                        {"C", 50.0, 59.99, "Average"},
                        {"D", 40.0, 49.99, "Pass"},
                        {"F", 0.0, 39.99, "Fail"}
                };
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    for (Object[] row : defaults) {
                        ps.setString(1, (String) row[0]);
                        ps.setDouble(2, (Double) row[1]);
                        ps.setDouble(3, (Double) row[2]);
                        ps.setString(4, (String) row[3]);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
            }
        }
    }

    private void seedDefaultSettings(Connection conn) throws SQLException {
        upsertSettingIfAbsent(conn, "institution_name", "Northbridge Institute of Technology");
        upsertSettingIfAbsent(conn, "current_academic_year", "2026-2027");
    }

    private void upsertSettingIfAbsent(Connection conn, String key, String value) throws SQLException {
        String sql = "INSERT OR IGNORE INTO app_settings (setting_key, setting_value) VALUES (?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, key);
            ps.setString(2, value);
            ps.executeUpdate();
        }
    }

    private void seedInitialSampleDataIfFirstLaunch(Connection conn) throws SQLException {
        String checkSql = "SELECT setting_value FROM app_settings WHERE setting_key = 'sample_data_initialized'";
        try (PreparedStatement ps = conn.prepareStatement(checkSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return;
            }
        }
        insertSampleData(conn);
        String markSql = "INSERT OR REPLACE INTO app_settings (setting_key, setting_value) VALUES ('sample_data_initialized', 'true')";
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(markSql);
        }
    }

    /**
     * Inserts sample demonstration data (departments, courses, students, attendance,
     * examinations, and academic records). Safe to invoke on empty or existing DB.
     */
    public void insertSampleData(Connection conn) throws SQLException {
        long cseId = insertDeptIfAbsent(conn, "CSE", "Computer Science & Engineering", "Dr. Alan Vance", "Algorithms, Software Systems, and Computing Architecture");
        long eceId = insertDeptIfAbsent(conn, "ECE", "Electronics & Communication", "Dr. Meera Nair", "Embedded Systems, VLSI, and Signal Processing");
        long dsId = insertDeptIfAbsent(conn, "DS", "Data Science & AI", "Dr. Sophia Chen", "Machine Learning, Statistical Modeling, and Big Data");
        long meId = insertDeptIfAbsent(conn, "ME", "Mechanical Engineering", "Prof. Vikram Rao", "Thermodynamics, Robotics, and Manufacturing Systems");
        long bbaId = insertDeptIfAbsent(conn, "BBA", "Business Administration", "Prof. Claire Bennett", "Finance, Operations, and Organizational Management");

        long btechCse = insertCourseIfAbsent(conn, "BTECH-CSE", "B.Tech Computer Science", cseId, 4, 160, "Core software engineering and computer systems program");
        long mtechCse = insertCourseIfAbsent(conn, "MTECH-SE", "M.Tech Software Engineering", cseId, 2, 80, "Graduate specialization in enterprise architecture");
        long btechEce = insertCourseIfAbsent(conn, "BTECH-ECE", "B.Tech Electronics & Comm.", eceId, 4, 160, "Digital electronics and telecommunications");
        long bscDs = insertCourseIfAbsent(conn, "BSC-DS", "B.Sc Data Science & AI", dsId, 3, 120, "Applied machine learning and analytics");
        long btechMe = insertCourseIfAbsent(conn, "BTECH-ME", "B.Tech Mechanical Engg.", meId, 4, 160, "Design, mechanics, and mechatronics");
        long bbaGen = insertCourseIfAbsent(conn, "BBA-GEN", "Bachelor of Business Admin", bbaId, 3, 120, "Management, accounting, and business strategy");

        Object[][] students = {
                {"Aarav Sharma", "CSE2026001", "aarav.sharma@northbridge.edu", "+91-9876501001", "Male", "2005-03-14", cseId, btechCse, "2026-2027", "2026-08-01", "14 Maple Avenue, Sector 7", "ACTIVE"},
                {"Priya Patel", "CSE2026002", "priya.patel@northbridge.edu", "+91-9876501002", "Female", "2005-07-22", cseId, btechCse, "2026-2027", "2026-08-01", "89 Oakridge Crescent, Westview", "ACTIVE"},
                {"Liam O'Connor", "CSE2025014", "liam.oconnor@northbridge.edu", "+91-9876501003", "Male", "2004-11-09", cseId, mtechCse, "2025-2026", "2025-08-04", "402 Cedar Heights, North Park", "ACTIVE"},
                {"Ananya Iyer", "DS2026001", "ananya.iyer@northbridge.edu", "+91-9876501004", "Female", "2005-01-30", dsId, bscDs, "2026-2027", "2026-08-02", "22 Lotus Enclave, Riverdale", "ACTIVE"},
                {"Rohan Verma", "DS2025008", "rohan.verma@northbridge.edu", "+91-9876501005", "Male", "2004-06-18", dsId, bscDs, "2025-2026", "2025-08-05", "77 Silverline Road, Midtown", "ACTIVE"},
                {"Maya Lin", "ECE2026001", "maya.lin@northbridge.edu", "+91-9876501006", "Female", "2005-09-12", eceId, btechEce, "2026-2027", "2026-08-01", "19 Harbor View, Eastgate", "ACTIVE"},
                {"Kabir Malhotra", "ECE2024011", "kabir.malhotra@northbridge.edu", "+91-9876501007", "Male", "2003-12-03", eceId, btechEce, "2024-2025", "2024-08-07", "305 Pinecrest Colony", "ACTIVE"},
                {"Elena Rostova", "ME2026001", "elena.rostova@northbridge.edu", "+91-9876501008", "Female", "2005-04-27", meId, btechMe, "2026-2027", "2026-08-03", "51 Birchwood Lane", "ACTIVE"},
                {"Arjun Nair", "ME2025004", "arjun.nair@northbridge.edu", "+91-9876501009", "Male", "2004-08-19", meId, btechMe, "2025-2026", "2025-08-04", "118 Lakefront Drive", "ACTIVE"},
                {"Zara Siddiqui", "BBA2026001", "zara.siddiqui@northbridge.edu", "+91-9876501010", "Female", "2005-10-05", bbaId, bbaGen, "2026-2027", "2026-08-02", "63 Parkview Terrace", "ACTIVE"},
                {"Noah Kim", "BBA2025009", "noah.kim@northbridge.edu", "+91-9876501011", "Male", "2004-02-11", bbaId, bbaGen, "2025-2026", "2025-08-06", "94 Brookside Apartments", "ACTIVE"},
                {"Ishita Roy", "CSE2024022", "ishita.roy@northbridge.edu", "+91-9876501012", "Female", "2003-05-25", cseId, btechCse, "2024-2025", "2024-08-08", "12 Rosewood Street", "INACTIVE"},
                {"Devansh Kulkarni", "DS2026007", "devansh.k@northbridge.edu", "+91-9876501013", "Male", "2005-11-16", dsId, bscDs, "2026-2027", "2026-08-03", "408 Summit Plaza", "ACTIVE"},
                {"Hannah Brooks", "ECE2025015", "hannah.brooks@northbridge.edu", "+91-9876501014", "Female", "2004-07-07", eceId, btechEce, "2025-2026", "2025-08-05", "81 Meadowbrook Way", "ACTIVE"},
                {"Siddharth Joshi", "ME2023019", "siddharth.j@northbridge.edu", "+91-9876501015", "Male", "2002-09-29", meId, btechMe, "2023-2024", "2023-08-10", "27 University Road", "GRADUATED"}
        };

        long[] studentIds = new long[students.length];
        for (int i = 0; i < students.length; i++) {
            Object[] s = students[i];
            studentIds[i] = insertStudentIfAbsent(conn,
                    (String) s[0], (String) s[1], (String) s[2], (String) s[3],
                    (String) s[4], (String) s[5], (Long) s[6], (Long) s[7],
                    (String) s[8], (String) s[9], (String) s[10], (String) s[11]);
        }

        // Seed 5 recent days of attendance for active students
        LocalDate today = LocalDate.now();
        String[] statuses = {"PRESENT", "PRESENT", "PRESENT", "PRESENT", "ABSENT", "PRESENT", "LEAVE", "PRESENT"};
        String attSql = """
                INSERT OR IGNORE INTO attendance (student_id, attendance_date, status, remarks, is_sample)
                VALUES (?, ?, ?, ?, 1)
                """;
        try (PreparedStatement ps = conn.prepareStatement(attSql)) {
            for (int dayOffset = 4; dayOffset >= 0; dayOffset--) {
                String dateStr = today.minusDays(dayOffset).toString();
                for (int i = 0; i < studentIds.length; i++) {
                    if ("GRADUATED".equals(students[i][11]) || "INACTIVE".equals(students[i][11])) {
                        continue;
                    }
                    String status = statuses[(i + dayOffset) % statuses.length];
                    String remark = "LEAVE".equals(status) ? "Approved medical/academic leave"
                            : ("ABSENT".equals(status) ? "Unexcused absence" : "Attended lecture");
                    ps.setLong(1, studentIds[i]);
                    ps.setString(2, dateStr);
                    ps.setString(3, status);
                    ps.setString(4, remark);
                    ps.addBatch();
                }
            }
            ps.executeBatch();
        }

        // Seed Examinations and Academic Records
        long midTermId = insertExamIfAbsent(conn, "Mid-Semester Assessment", "2026-2027", today.minusDays(25).toString(), null, 100.0, "Centralized Mid-Semester Evaluation");
        long endTermId = insertExamIfAbsent(conn, "Final Term Examination", "2025-2026", today.minusDays(90).toString(), null, 100.0, "Annual End-Semester Examination");

        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[0], "Data Structures & Algorithms", 92.0, 100.0, "A+", "Top performer in lab evaluation");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[0], "Database Management Systems", 88.0, 100.0, "A", "Strong SQL design");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[0], "Operating Systems", 84.0, 100.0, "A", "Consistent coursework");

        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[1], "Data Structures & Algorithms", 95.0, 100.0, "A+", "Outstanding coding efficiency");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[1], "Database Management Systems", 91.0, 100.0, "A+", "Excellent normalization project");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[1], "Operating Systems", 89.0, 100.0, "A", "Well-structured kernel report");

        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[3], "Statistical Learning", 86.0, 100.0, "A", "Strong mathematical rigor");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[3], "Python for Data Science", 93.0, 100.0, "A+", "Clean analytical pipelines");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[3], "Linear Algebra", 78.0, 100.0, "B+", "Good problem solving");

        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[5], "Digital Signal Processing", 81.0, 100.0, "A", "Solid filter design");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[5], "Microcontrollers", 74.0, 100.0, "B+", "Good hardware interfacing");

        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[7], "Thermodynamics", 68.0, 100.0, "B", "Steady progress");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[7], "Fluid Mechanics", 73.0, 100.0, "B+", "Good lab accuracy");

        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[9], "Corporate Finance", 88.0, 100.0, "A", "Insightful case study");
        insertAcademicRecordIfAbsent(conn, midTermId, studentIds[9], "Organizational Behavior", 82.0, 100.0, "A", "Strong presentation");

        insertAcademicRecordIfAbsent(conn, endTermId, studentIds[2], "Software Architecture", 90.0, 100.0, "A+", "Distinction");
        insertAcademicRecordIfAbsent(conn, endTermId, studentIds[2], "Distributed Systems", 85.0, 100.0, "A", "Strong consensus proof");
        insertAcademicRecordIfAbsent(conn, endTermId, studentIds[4], "Machine Learning", 76.0, 100.0, "B+", "Good model tuning");
        insertAcademicRecordIfAbsent(conn, endTermId, studentIds[10], "Business Analytics", 58.0, 100.0, "C", "Needs improvement in quantitative section");
    }

    private long insertDeptIfAbsent(Connection conn, String code, String name, String hod, String desc) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM departments WHERE code = ?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        String sql = "INSERT INTO departments (code, name, head_of_department, description, is_sample) VALUES (?, ?, ?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setString(3, hod);
            ps.setString(4, desc);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private long insertCourseIfAbsent(Connection conn, String code, String name, long deptId, int duration, int credits, String desc) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM courses WHERE code = ?")) {
            ps.setString(1, code);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        String sql = "INSERT INTO courses (code, name, department_id, duration_years, credits, description, is_sample) VALUES (?, ?, ?, ?, ?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, code);
            ps.setString(2, name);
            ps.setLong(3, deptId);
            ps.setInt(4, duration);
            ps.setInt(5, credits);
            ps.setString(6, desc);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private long insertStudentIfAbsent(Connection conn, String fullName, String rollNumber, String email,
                                       String phone, String gender, String dob, long deptId, long courseId,
                                       String academicYear, String admissionDate, String address, String status) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM students WHERE roll_number = ?")) {
            ps.setString(1, rollNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        String sql = """
                INSERT INTO students (full_name, roll_number, email, phone, gender, date_of_birth,
                                      department_id, course_id, academic_year, admission_date, address, status, is_sample)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 1)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, fullName);
            ps.setString(2, rollNumber);
            ps.setString(3, email);
            ps.setString(4, phone);
            ps.setString(5, gender);
            ps.setString(6, dob);
            ps.setLong(7, deptId);
            ps.setLong(8, courseId);
            ps.setString(9, academicYear);
            ps.setString(10, admissionDate);
            ps.setString(11, address);
            ps.setString(12, status);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private long insertExamIfAbsent(Connection conn, String name, String academicYear, String examDate,
                                    Long deptId, double maxMarks, String description) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT id FROM examinations WHERE name = ? AND academic_year = ?")) {
            ps.setString(1, name);
            ps.setString(2, academicYear);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getLong(1);
            }
        }
        String sql = "INSERT INTO examinations (name, academic_year, exam_date, department_id, max_marks_per_subject, description, is_sample) VALUES (?, ?, ?, ?, ?, ?, 1)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, academicYear);
            ps.setString(3, examDate);
            if (deptId == null) {
                ps.setNull(4, java.sql.Types.INTEGER);
            } else {
                ps.setLong(4, deptId);
            }
            ps.setDouble(5, maxMarks);
            ps.setString(6, description);
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private void insertAcademicRecordIfAbsent(Connection conn, long examId, long studentId, String subject,
                                              double marks, double maxMarks, String grade, String remarks) throws SQLException {
        double pct = Math.round((marks / maxMarks) * 10000.0) / 100.0;
        String sql = """
                INSERT OR IGNORE INTO academic_records
                    (examination_id, student_id, subject_name, marks_obtained, max_marks, percentage, grade, remarks, is_sample)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1)
                """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, examId);
            ps.setLong(2, studentId);
            ps.setString(3, subject);
            ps.setDouble(4, marks);
            ps.setDouble(5, maxMarks);
            ps.setDouble(6, pct);
            ps.setString(7, grade);
            ps.setString(8, remarks);
            ps.executeUpdate();
        }
    }
}
