package com.sms.service;

import com.sms.dao.CourseDao;
import com.sms.dao.DepartmentDao;
import com.sms.dao.StudentDao;
import com.sms.model.Course;
import com.sms.model.Student;
import com.sms.util.BusinessException;
import com.sms.util.ValidationException;
import com.sms.util.ValidationUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Business logic and validation for student CRUD, search, and filtering.
 */
public class StudentService {
    private final StudentDao studentDao;
    private final DepartmentDao departmentDao;
    private final CourseDao courseDao;

    public StudentService(StudentDao studentDao, DepartmentDao departmentDao, CourseDao courseDao) {
        this.studentDao = studentDao;
        this.departmentDao = departmentDao;
        this.courseDao = courseDao;
    }

    public List<Student> searchStudents(String query, Long departmentId, String academicYear) {
        return studentDao.search(query, departmentId, academicYear);
    }

    public List<Student> getActiveStudents(Long departmentId) {
        return studentDao.findAllActive(departmentId);
    }

    public Optional<Student> getStudentById(long id) {
        return studentDao.findById(id);
    }

    public List<String> getAcademicYears() {
        return studentDao.findDistinctAcademicYears();
    }

    public Student saveStudent(Student student) {
        String fullName = ValidationUtil.requireNonBlank(student.getFullName(), "Full name");
        String rollNumber = ValidationUtil.requireValidRollNumber(student.getRollNumber());
        String email = ValidationUtil.requireValidEmail(student.getEmail());
        String phone = ValidationUtil.requireValidPhone(student.getPhone());
        String gender = ValidationUtil.requireNonBlank(student.getGender(), "Gender");
        if (!"Male".equals(gender) && !"Female".equals(gender) && !"Other".equals(gender)) {
            throw new ValidationException("Gender must be Male, Female, or Other.");
        }

        LocalDate dob = ValidationUtil.requireValidDate(student.getDateOfBirth(), "Date of birth");
        LocalDate admission = ValidationUtil.requireValidDate(student.getAdmissionDate(), "Admission date");
        if (!dob.isBefore(admission)) {
            throw new ValidationException("Date of birth must be earlier than the admission date.");
        }
        if (dob.isAfter(LocalDate.now().minusYears(14))) {
            throw new ValidationException("Student must be at least 14 years old.");
        }

        if (student.getDepartmentId() <= 0 || departmentDao.findById(student.getDepartmentId()).isEmpty()) {
            throw new ValidationException("Please select a valid department.");
        }

        Course course = courseDao.findById(student.getCourseId())
                .orElseThrow(() -> new ValidationException("Please select a valid course."));
        if (course.getDepartmentId() != student.getDepartmentId()) {
            throw new BusinessException("Selected course does not belong to the chosen department.");
        }

        String academicYear = ValidationUtil.requireNonBlank(student.getAcademicYear(), "Academic year");
        String address = ValidationUtil.requireNonBlank(student.getAddress(), "Address");
        String status = (student.getStatus() == null || student.getStatus().isBlank()) ? "ACTIVE" : student.getStatus().trim().toUpperCase();
        if (!"ACTIVE".equals(status) && !"INACTIVE".equals(status) && !"GRADUATED".equals(status)) {
            throw new ValidationException("Invalid student status.");
        }

        Long excludeId = student.getId() > 0 ? student.getId() : null;
        if (studentDao.existsByRollNumber(rollNumber, excludeId)) {
            throw new BusinessException("Roll number '" + rollNumber + "' is already assigned to another student.");
        }
        if (studentDao.existsByEmail(email, excludeId)) {
            throw new BusinessException("Email '" + email + "' is already registered to another student.");
        }

        student.setFullName(fullName);
        student.setRollNumber(rollNumber);
        student.setEmail(email);
        student.setPhone(phone);
        student.setGender(gender);
        student.setDateOfBirth(dob.toString());
        student.setAcademicYear(academicYear);
        student.setAdmissionDate(admission.toString());
        student.setAddress(address);
        student.setStatus(status);

        if (student.getId() <= 0) {
            return studentDao.insert(student);
        } else {
            studentDao.update(student);
            return studentDao.findById(student.getId()).orElse(student);
        }
    }

    public void deleteStudent(long studentId) {
        studentDao.delete(studentId);
    }
}
