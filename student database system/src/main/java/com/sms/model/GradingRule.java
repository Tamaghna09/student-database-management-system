package com.sms.model;

/**
 * Configurable grade threshold rule.
 */
public class GradingRule {
    private long id;
    private String gradeLabel;
    private double minPercentage;
    private double maxPercentage;
    private String description;

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getGradeLabel() { return gradeLabel; }
    public void setGradeLabel(String gradeLabel) { this.gradeLabel = gradeLabel; }

    public double getMinPercentage() { return minPercentage; }
    public void setMinPercentage(double minPercentage) { this.minPercentage = minPercentage; }

    public double getMaxPercentage() { return maxPercentage; }
    public void setMaxPercentage(double maxPercentage) { this.maxPercentage = maxPercentage; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
