# Student Management System (Java 21 + Swing + SQLite)

A complete offline desktop **Student Management System** built strictly in **Java 21** using **Java Swing** for the graphical user interface, **SQLite** with **JDBC** for relational data persistence, and **Maven** for build and dependency management.

---

## Features

1. **Administrator Authentication & Security**
   - Salted **PBKDF2WithHmacSHA256** password hashing (16-byte random salt, 65,536 iterations).
   - Mandatory password change enforced after the initial login.
   - Unauthorized access guard preventing unauthenticated dashboard initialization.
   - Secure logout confirmation returning to the login screen.

2. **Interactive Dashboard**
   - Live KPI cards: Registered Students, Active Students, Departments, Courses, and Overall Attendance Rate.
   - Custom `Graphics2D` charts: **Student Distribution by Department** (bar chart) and **Attendance Breakdown** (donut chart).
   - **Recently Added Students** quick overview table.

3. **Student Management (Full CRUD)**
   - Add, view detailed profile, update, and delete student records (with confirmation).
   - Live search by full name, roll number, or email address.
   - Filter by department and academic year.
   - Prevents duplicate roll numbers, duplicate emails, invalid email/phone/date formats, and department-course mismatches.

4. **Department & Course Management**
   - Add, edit, and delete departments with real-time student and course counts.
   - Prevents deleting departments that have enrolled students or linked courses.
   - Manage courses assigned to departments with duration and credit tracking.

5. **Attendance Management**
   - Mark daily attendance (`PRESENT`, `ABSENT`, `LEAVE`) with optional remarks and bulk "Mark All Present".
   - Filter attendance records by date, student, and department.
   - Automatic per-student attendance percentage calculation.

6. **Academic Records & Configurable Grading**
   - Create examinations and record subject-wise marks per student with live grade preview.
   - Automatic calculation of total marks, overall percentage, and grade assignment.
   - Student Academic Performance / Transcript breakdown view.
   - Editable **Grading Rules** table (grade labels, min/max percentages, overlap validation).

7. **Reports & CSV Export**
   - Five built-in analytical reports:
     1. Complete Student Records
     2. Department-wise Student Distribution
     3. Attendance Summary Report
     4. Academic Performance Report
     5. Student Admission Records
   - RFC-4180 compliant **CSV export** (with UTF-8 BOM for Microsoft Excel compatibility).

8. **Settings & Demonstration Sample Data**
   - Update administrator display name, change password, and customize institution title.
   - Preloaded sample data (5 departments, 6 courses, 15 students, attendance, and exam marks) with one-click **Remove Sample Data** and **Restore Sample Data** controls.

---

## Default Login Credentials

On the first application launch, a default administrator account is automatically created:

- **Username:** `admin`
- **Password:** `Admin@123`

> **Security Requirement:** You will be prompted to change this default password immediately after your first successful login before entering the dashboard.

---

## Project Architecture

```text
src/main/java/com/sms/
├── Main.java                       # Application entry point
├── controller/
│   ├── AppController.java          # Auth flow, screen transitions, access guard
│   └── ApplicationContext.java     # Dependency wiring for DB, DAOs, and Services
├── database/
│   └── DatabaseManager.java        # SQLite connection, schema init, seeding
├── model/                          # Domain entities & DTOs
├── dao/                            # JDBC PreparedStatement data access objects
├── service/                        # Business logic, validation, CSV & reporting
├── util/                           # PasswordHasher, ValidationUtil, CsvExporter
└── view/
    ├── LoginFrame.java             # Split-pane administrator login screen
    ├── MainFrame.java              # Responsive dashboard shell & navigation
    ├── theme/Theme.java            # Color palette, fonts, spacing tokens
    ├── components/                 # Custom Swing cards, buttons, tables, charts, sidebar
    ├── dialogs/                    # Modal forms & student profile dialog
    └── panels/                     # Dashboard, Students, Depts, Courses, Attendance, Academics, Reports, Settings
```

---

## Database Schema (SQLite)

The database is stored locally at `data/sms.db` and initialized automatically on first launch with `PRAGMA foreign_keys = ON`.

| Table | Purpose | Key Constraints |
|---|---|---|
| `admins` | Administrator credentials & security flags | `PK(id)`, `UNIQUE(username)`, PBKDF2 hash + salt |
| `departments` | Academic departments | `PK(id)`, `UNIQUE(code)`, `UNIQUE(name)` |
| `courses` | Degree programs linked to departments | `PK(id)`, `UNIQUE(code)`, `FK(department_id -> departments.id) ON DELETE RESTRICT` |
| `students` | Student profile & enrollment records | `PK(id)`, `UNIQUE(roll_number)`, `UNIQUE(email)`, `FK(department_id)`, `FK(course_id)` |
| `attendance` | Daily student attendance entries | `PK(id)`, `UNIQUE(student_id, attendance_date)`, `CHECK(status IN ('PRESENT','ABSENT','LEAVE'))`, `FK(student_id) ON DELETE CASCADE` |
| `examinations` | Examination events | `PK(id)`, `UNIQUE(name, academic_year)`, `FK(department_id) ON DELETE SET NULL` |
| `academic_records` | Subject-wise examination marks & grades | `PK(id)`, `UNIQUE(examination_id, student_id, subject_name)`, `CHECK(marks_obtained <= max_marks)`, `FK(examination_id)`, `FK(student_id)` |
| `grading_rules` | Configurable percentage-to-grade tiers | `PK(id)`, `UNIQUE(grade_label)`, `CHECK(min_percentage <= max_percentage)` |
| `app_settings` | Persisted application settings | `PK(setting_key)` |

---

## Setup & Execution Instructions

### Prerequisites
- **Java 21 (JDK 21)**
- **Apache Maven 3.8+** (optional if running the packaged JAR directly)

### Option 1: Quick Launch on Windows
Double-click `run.bat` or run it from PowerShell/CMD:
```bat
run.bat
```

### Option 2: Run with Maven
```bash
mvn clean test package
mvn exec:java
```

### Option 3: Run the Packaged Fat JAR (Offline)
```bash
java -jar target/student-management-system-1.0.0.jar
```

---

## Automated Tests

Run the JUnit 5 integration and Swing smoke test suite:
```bash
mvn test
```
Tests verify administrator authentication & PBKDF2 hashing, forced password changes, student CRUD & duplicate/format validation, department/course foreign-key protection, attendance percentage calculation, configurable grading rules, all 5 CSV reports, Swing panel initialization & unauthorized access guard, and SQLite persistence across restarts.
