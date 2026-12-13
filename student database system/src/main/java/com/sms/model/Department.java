package com.sms.model;

/**
 * Academic department entity with derived student and course counts.
 */
public class Department {
    private long id;
    private String code;
    private String name;
    private String headOfDepartment;
    private String description;
    private boolean sample;
    private String createdAt;
    private int studentCount;
    private int courseCount;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getHeadOfDepartment() { return headOfDepartment; }
    public void setHeadOfDepartment(String headOfDepartment) { this.headOfDepartment = headOfDepartment; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isSample() { return sample; }
    public void setSample(boolean sample) { this.sample = sample; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public int getStudentCount() { return studentCount; }
    public void setStudentCount(int studentCount) { this.studentCount = studentCount; }

    public int getCourseCount() { return courseCount; }
    public void setCourseCount(int courseCount) { this.courseCount = courseCount; }

    @Override
    public String toString() {
        return code + " - " + name;
    }
}
