package com.sms.model;

import java.util.List;

/**
 * Summarized academic performance for a student across an examination or all exams.
 */
public class StudentPerformanceSummary {
    private long studentId;
    private String rollNumber;
    private String studentName;
    private String departmentName;
    private String examinationName;
    private int subjectCount;
    private double totalMarksObtained;
    private double totalMaxMarks;
    private double overallPercentage;
    private String overallGrade;
    private List<AcademicRecord> subjectRecords;

    public long getStudentId() { return studentId; }
    public void setStudentId(long studentId) { this.studentId = studentId; }

    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }

    public String getStudentName() { return studentName; }
    public void setStudentName(String studentName) { this.studentName = studentName; }

    public String getDepartmentName() { return departmentName; }
    public void setDepartmentName(String departmentName) { this.departmentName = departmentName; }

    public String getExaminationName() { return examinationName; }
    public void setExaminationName(String examinationName) { this.examinationName = examinationName; }

    public int getSubjectCount() { return subjectCount; }
    public void setSubjectCount(int subjectCount) { this.subjectCount = subjectCount; }

    public double getTotalMarksObtained() { return totalMarksObtained; }
    public void setTotalMarksObtained(double totalMarksObtained) { this.totalMarksObtained = totalMarksObtained; }

    public double getTotalMaxMarks() { return totalMaxMarks; }
    public void setTotalMaxMarks(double totalMaxMarks) { this.totalMaxMarks = totalMaxMarks; }

    public double getOverallPercentage() { return overallPercentage; }
    public void setOverallPercentage(double overallPercentage) { this.overallPercentage = overallPercentage; }

    public String getOverallGrade() { return overallGrade; }
    public void setOverallGrade(String overallGrade) { this.overallGrade = overallGrade; }

    public List<AcademicRecord> getSubjectRecords() { return subjectRecords; }
    public void setSubjectRecords(List<AcademicRecord> subjectRecords) { this.subjectRecords = subjectRecords; }
}
