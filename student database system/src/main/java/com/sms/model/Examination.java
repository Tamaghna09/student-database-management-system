package com.sms.model;

/**
 * Examination event entity.
 */
public class Examination {
    private long id;
    private String name;
    private String academicYear;
    private String examDate;
    private Long departmentId;
    private String departmentName;
    private double maxMarksPerSubject;
    private String description;
    private boolean sample;
    private String createdAt;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

    public String getExamDate() { return examDate; }
    public void setExamDate(String examDate) { this.examDate = examDate; }

    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }

    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

    public double getMaxMarksPerSubject() { return maxMarksPerSubject; }
    public void setMaxMarksPerSubject(double maxMarksPerSubject) { this.maxMarksPerSubject = maxMarksPerSubject; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isSample() { return sample; }
    public void setSample(boolean sample) { this.sample = sample; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    @Override
    public String toString() {
        return name + " (" + academicYear + ")";
    }
}
