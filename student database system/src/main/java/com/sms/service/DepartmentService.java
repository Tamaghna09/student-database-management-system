package com.sms.service;

import com.sms.dao.DepartmentDao;
import com.sms.model.Department;
import com.sms.util.BusinessException;
import com.sms.util.ValidationUtil;

import java.util.List;

/**
 * Business logic and validation for academic departments.
 */
public class DepartmentService {
    private final DepartmentDao departmentDao;

    public DepartmentService(DepartmentDao departmentDao) {
        this.departmentDao = departmentDao;
    }

    public List<Department> getAllDepartments() {
        return departmentDao.findAll();
    }

    public Department saveDepartment(Department dept) {
        String code = ValidationUtil.requireValidCode(dept.getCode(), "Department code");
        String name = ValidationUtil.requireNonBlank(dept.getName(), "Department name");
        String hod = dept.getHeadOfDepartment() == null ? "" : dept.getHeadOfDepartment().trim();
        String desc = dept.getDescription() == null ? "" : dept.getDescription().trim();

        Long excludeId = dept.getId() > 0 ? dept.getId() : null;
        if (departmentDao.existsByCodeOrName(code, name, excludeId)) {
            throw new BusinessException("A department with this code or name already exists.");
        }

        dept.setCode(code);
        dept.setName(name);
        dept.setHeadOfDepartment(hod);
        dept.setDescription(desc);

        if (dept.getId() <= 0) {
            return departmentDao.insert(dept);
        } else {
            departmentDao.update(dept);
            return departmentDao.findById(dept.getId()).orElse(dept);
        }
    }

    public void deleteDepartment(long departmentId) {
        int studentCount = departmentDao.countStudents(departmentId);
        if (studentCount > 0) {
            throw new BusinessException(
                    "Cannot delete department: " + studentCount + " student record(s) are currently assigned to it."
            );
        }
        int courseCount = departmentDao.countCourses(departmentId);
        if (courseCount > 0) {
            throw new BusinessException(
                    "Cannot delete department: " + courseCount + " course(s) are currently linked to it. Delete or reassign those courses first."
            );
        }
        departmentDao.delete(departmentId);
    }
}
