package com.sms.service;

import com.sms.dao.AcademicRecordDao;
import com.sms.dao.ExaminationDao;
import com.sms.dao.GradingRuleDao;
import com.sms.dao.StudentDao;
import com.sms.model.AcademicRecord;
import com.sms.model.Examination;
import com.sms.model.GradingRule;
import com.sms.model.StudentPerformanceSummary;
import com.sms.util.BusinessException;
import com.sms.util.ValidationException;
import com.sms.util.ValidationUtil;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Business logic for examinations, subject-wise marks, grading rules, and student academic summaries.
 */
public class AcademicService {
    private final ExaminationDao examinationDao;
    private final AcademicRecordDao academicRecordDao;
    private final GradingRuleDao gradingRuleDao;
    private final StudentDao studentDao;

    public AcademicService(ExaminationDao examinationDao,
                           AcademicRecordDao academicRecordDao,
                           GradingRuleDao gradingRuleDao,
                           StudentDao studentDao) {
        this.examinationDao = examinationDao;
        this.academicRecordDao = academicRecordDao;
        this.gradingRuleDao = gradingRuleDao;
        this.studentDao = studentDao;
    }

    public List<Examination> getAllExaminations() {
        return examinationDao.findAll();
    }

    public Examination createExamination(Examination exam) {
        String name = ValidationUtil.requireNonBlank(exam.getName(), "Examination name");
        String year = ValidationUtil.requireNonBlank(exam.getAcademicYear(), "Academic year");
        LocalDate examDate = ValidationUtil.requireValidDate(exam.getExamDate(), "Exam date");
        if (exam.getMaxMarksPerSubject() <= 0 || exam.getMaxMarksPerSubject() > 1000) {
            throw new ValidationException("Max marks per subject must be between 1 and 1000.");
        }
        if (examinationDao.existsByNameAndYear(name, year, null)) {
            throw new BusinessException("An examination named '" + name + "' already exists for " + year + ".");
        }
        exam.setName(name);
        exam.setAcademicYear(year);
        exam.setExamDate(examDate.toString());
        exam.setDescription(exam.getDescription() == null ? "" : exam.getDescription().trim());
        return examinationDao.insert(exam);
    }

    public void deleteExamination(long examinationId) {
        examinationDao.delete(examinationId);
    }

    public List<AcademicRecord> getAcademicRecords(Long examinationId, Long studentId, Long departmentId) {
        return academicRecordDao.findByFilters(examinationId, studentId, departmentId);
    }

    public AcademicRecord saveAcademicRecord(AcademicRecord record) {
        if (record.getExaminationId() <= 0 || examinationDao.findById(record.getExaminationId()).isEmpty()) {
            throw new ValidationException("Please select a valid examination.");
        }
        if (record.getStudentId() <= 0 || studentDao.findById(record.getStudentId()).isEmpty()) {
            throw new ValidationException("Please select a valid student.");
        }
        String subject = ValidationUtil.requireNonBlank(record.getSubjectName(), "Subject name");
        if (record.getMaxMarks() <= 0) {
            throw new ValidationException("Maximum marks must be greater than 0.");
        }
        if (record.getMarksObtained() < 0 || record.getMarksObtained() > record.getMaxMarks()) {
            throw new ValidationException("Marks obtained must be between 0 and " + record.getMaxMarks() + ".");
        }

        double pct = Math.round((record.getMarksObtained() / record.getMaxMarks()) * 10000.0) / 100.0;
        String grade = resolveGrade(pct);

        record.setSubjectName(subject);
        record.setPercentage(pct);
        record.setGrade(grade);
        record.setRemarks(record.getRemarks() == null ? "" : record.getRemarks().trim());

        academicRecordDao.upsertRecord(record);
        return record;
    }

    public void deleteAcademicRecord(long recordId) {
        academicRecordDao.delete(recordId);
    }

    public List<GradingRule> getGradingRules() {
        return gradingRuleDao.findAllOrderedDesc();
    }

    public void saveGradingRules(List<GradingRule> rules) {
        if (rules == null || rules.isEmpty()) {
            throw new ValidationException("At least one grading rule is required.");
        }
        Set<String> seenLabels = new HashSet<>();
        List<GradingRule> cleaned = new ArrayList<>();
        for (GradingRule r : rules) {
            String label = ValidationUtil.requireNonBlank(r.getGradeLabel(), "Grade label").toUpperCase();
            if (!seenLabels.add(label)) {
                throw new ValidationException("Duplicate grade label: " + label);
            }
            if (r.getMinPercentage() < 0 || r.getMaxPercentage() > 100 || r.getMinPercentage() > r.getMaxPercentage()) {
                throw new ValidationException("Invalid percentage range for grade " + label + ".");
            }
            GradingRule copy = new GradingRule();
            copy.setGradeLabel(label);
            copy.setMinPercentage(r.getMinPercentage());
            copy.setMaxPercentage(r.getMaxPercentage());
            copy.setDescription(r.getDescription() == null ? "" : r.getDescription().trim());
            cleaned.add(copy);
        }

        cleaned.sort(Comparator.comparingDouble(GradingRule::getMinPercentage));
        for (int i = 1; i < cleaned.size(); i++) {
            GradingRule prev = cleaned.get(i - 1);
            GradingRule curr = cleaned.get(i);
            if (curr.getMinPercentage() <= prev.getMaxPercentage()) {
                throw new ValidationException("Grade ranges overlap between '" + prev.getGradeLabel()
                        + "' and '" + curr.getGradeLabel() + "'.");
            }
        }
        gradingRuleDao.replaceAll(cleaned);
    }

    public String resolveGrade(double percentage) {
        List<GradingRule> rules = gradingRuleDao.findAllOrderedDesc();
        for (GradingRule rule : rules) {
            if (percentage >= rule.getMinPercentage() && percentage <= rule.getMaxPercentage()) {
                return rule.getGradeLabel();
            }
        }
        // Fallback if gap exists due to custom decimal rounding
        for (GradingRule rule : rules) {
            if (percentage >= rule.getMinPercentage()) {
                return rule.getGradeLabel();
            }
        }
        return "N/A";
    }

    public List<StudentPerformanceSummary> getStudentPerformanceSummaries(Long examinationId, Long studentId, Long departmentId) {
        List<AcademicRecord> records = academicRecordDao.findByFilters(examinationId, studentId, departmentId);
        Map<String, List<AcademicRecord>> grouped = new LinkedHashMap<>();
        for (AcademicRecord r : records) {
            String key = r.getStudentId() + "::" + r.getExaminationId();
            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(r);
        }

        List<StudentPerformanceSummary> summaries = new ArrayList<>();
        for (List<AcademicRecord> group : grouped.values()) {
            AcademicRecord first = group.get(0);
            double totalObtained = 0.0;
            double totalMax = 0.0;
            for (AcademicRecord r : group) {
                totalObtained += r.getMarksObtained();
                totalMax += r.getMaxMarks();
            }
            double pct = totalMax == 0 ? 0.0 : Math.round((totalObtained / totalMax) * 10000.0) / 100.0;
            StudentPerformanceSummary summary = new StudentPerformanceSummary();
            summary.setStudentId(first.getStudentId());
            summary.setRollNumber(first.getRollNumber());
            summary.setStudentName(first.getStudentName());
            summary.setDepartmentName(first.getDepartmentName());
            summary.setExaminationName(first.getExaminationName() + " (" + first.getAcademicYear() + ")");
            summary.setSubjectCount(group.size());
            summary.setTotalMarksObtained(Math.round(totalObtained * 100.0) / 100.0);
            summary.setTotalMaxMarks(Math.round(totalMax * 100.0) / 100.0);
            summary.setOverallPercentage(pct);
            summary.setOverallGrade(resolveGrade(pct));
            summary.setSubjectRecords(group);
            summaries.add(summary);
        }
        return summaries;
    }
}
