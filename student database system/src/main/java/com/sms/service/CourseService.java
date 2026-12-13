package com.sms.service;

import com.sms.dao.CourseDao;
import com.sms.dao.DepartmentDao;
import com.sms.model.Course;
import com.sms.util.BusinessException;
import com.sms.util.ValidationException;
import com.sms.util.ValidationUtil;

import java.util.List;

/**
 * Business logic and validation for courses.
 */
public class CourseService {
    private final CourseDao courseDao;
    private final DepartmentDao departmentDao;

    public CourseService(CourseDao courseDao, DepartmentDao departmentDao) {
        this.courseDao = courseDao;
        this.departmentDao = departmentDao;
    }

    public List<Course> getCourses(Long departmentIdFilter) {
        return courseDao.findAll(departmentIdFilter);
    }

    public Course saveCourse(Course course) {
        String code = ValidationUtil.requireValidCode(course.getCode(), "Course code");
        String name = ValidationUtil.requireNonBlank(course.getName(), "Course name");
        if (course.getDepartmentId() <= 0 || departmentDao.findById(course.getDepartmentId()).isEmpty()) {
            throw new ValidationException("Please select a valid department.");
        }
        if (course.getDurationYears() < 1 || course.getDurationYears() > 10) {
            throw new ValidationException("Course duration must be between 1 and 10 years.");
        }
        if (course.getCredits() < 1 || course.getCredits() > 500) {
            throw new ValidationException("Credits must be between 1 and 500.");
        }

        Long excludeId = course.getId() > 0 ? course.getId() : null;
        if (courseDao.existsByCode(code, excludeId)) {
            throw new BusinessException("A course with code '" + code + "' already exists.");
        }

        course.setCode(code);
        course.setName(name);
        course.setDescription(course.getDescription() == null ? "" : course.getDescription().trim());

        if (course.getId() <= 0) {
            return courseDao.insert(course);
        } else {
            courseDao.update(course);
            return courseDao.findById(course.getId()).orElse(course);
        }
    }

    public void deleteCourse(long courseId) {
        int enrolled = courseDao.countEnrolledStudents(courseId);
        if (enrolled > 0) {
            throw new BusinessException(
                    "Cannot delete course: " + enrolled + " student(s) are currently enrolled in this course."
            );
        }
        courseDao.delete(courseId);
    }
}
