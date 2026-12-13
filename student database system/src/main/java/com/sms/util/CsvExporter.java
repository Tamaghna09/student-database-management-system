package com.sms.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * RFC-4180 compliant CSV writer for exporting reports.
 */
public final class CsvExporter {
    private CsvExporter() {
    }

    public static void writeCsv(Path destination, List<String> headers, List<List<String>> rows) throws IOException {
        if (destination.getParent() != null) {
            Files.createDirectories(destination.getParent());
        }
        try (BufferedWriter writer = Files.newBufferedWriter(destination, StandardCharsets.UTF_8)) {
            writer.write('\uFEFF'); // UTF-8 BOM for clean Excel opening on Windows
            writer.write(formatRow(headers));
            writer.newLine();
            for (List<String> row : rows) {
                writer.write(formatRow(row));
                writer.newLine();
            }
        }
    }

    public static String formatRow(List<String> cells) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeCell(cells.get(i)));
        }
        return sb.toString();
    }

    public static String escapeCell(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",") || value.contains("\"")
                || value.contains("\n") || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
