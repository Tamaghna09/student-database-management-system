package com.sms.model;

import java.util.List;

/**
 * Tabular report result ready for Swing JTable display and CSV export.
 */
public class ReportData {
    private final String title;
    private final List<String> headers;
    private final List<List<String>> rows;
    private final String summary;

    public ReportData(String title, List<String> headers, List<List<String>> rows, String summary) {
        this.title = title;
        this.headers = headers;
        this.rows = rows;
        this.summary = summary;
    }

    public String getTitle() { return title; }
    public List<String> getHeaders() { return headers; }
    public List<List<String>> getRows() { return rows; }
    public String getSummary() { return summary; }
}
