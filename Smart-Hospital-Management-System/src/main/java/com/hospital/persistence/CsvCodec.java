package com.hospital.persistence;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CsvCodec {

    public String escapeRow(List<String> fields) {
        if (fields == null || fields.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(escapeField(fields.get(i)));
        }
        return sb.toString();
    }

    public String escapeField(String raw) {
        if (raw == null) {
            return "";
        }
        boolean needsQuotes = raw.indexOf(',') >= 0
                || raw.indexOf('"') >= 0
                || raw.indexOf('\n') >= 0
                || raw.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return raw;
        }
        StringBuilder sb = new StringBuilder(raw.length() + 4);
        sb.append('"');
        for (int i = 0; i < raw.length(); i++) {
            char ch = raw.charAt(i);
            if (ch == '"') {
                sb.append("\"\"");
            } else {
                sb.append(ch);
            }
        }
        sb.append('"');
        return sb.toString();
    }

    public List<String> parseLine(String line, int expectedCols) {
        if (line == null) {
            throw new IllegalArgumentException("CSV line must not be null.");
        }
        List<String> fields = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        boolean fieldStartedWithQuote = false;

        int len = line.length();
        for (int i = 0; i < len; i++) {
            char ch = line.charAt(i);
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < len && line.charAt(i + 1) == '"') {
                        current.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    current.append(ch);
                }
            } else {
                if (ch == '"') {
                    if (current.length() == 0 && !fieldStartedWithQuote) {
                        inQuotes = true;
                        fieldStartedWithQuote = true;
                    } else {
                        throw new IllegalArgumentException("Unexpected quote inside unquoted CSV field.");
                    }
                } else if (ch == ',') {
                    fields.add(current.toString());
                    current.setLength(0);
                    fieldStartedWithQuote = false;
                } else {
                    if (fieldStartedWithQuote) {
                        throw new IllegalArgumentException("Unexpected characters after closing CSV quote.");
                    }
                    current.append(ch);
                }
            }
        }
        if (inQuotes) {
            throw new IllegalArgumentException("Unclosed quote in CSV record.");
        }
        fields.add(current.toString());

        if (expectedCols > 0 && fields.size() != expectedCols) {
            throw new IllegalArgumentException(
                    "Expected " + expectedCols + " CSV columns, but found " + fields.size() + ".");
        }
        return Collections.unmodifiableList(fields);
    }

    public List<String> splitLogicalRecords(String rawContent) {
        if (rawContent == null || rawContent.isEmpty()) {
            return List.of();
        }
        List<String> records = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;

        for (int i = 0; i < rawContent.length(); i++) {
            char ch = rawContent.charAt(i);
            if (ch == '"') {
                current.append(ch);
                if (inQuotes && i + 1 < rawContent.length() && rawContent.charAt(i + 1) == '"') {
                    current.append('"');
                    i++;
                } else {
                    inQuotes = !inQuotes;
                }
            } else if (!inQuotes && (ch == '\n' || ch == '\r')) {
                if (ch == '\r' && i + 1 < rawContent.length() && rawContent.charAt(i + 1) == '\n') {
                    i++;
                }
                if (current.length() > 0) {
                    records.add(current.toString());
                    current.setLength(0);
                }
            } else {
                current.append(ch);
            }
        }
        if (current.length() > 0) {
            records.add(current.toString());
        }
        return records;
    }

    public String encodeList(List<String> items) {
        if (items == null || items.isEmpty()) {
            return "";
        }
        List<String> cleaned = new ArrayList<>();
        for (String item : items) {
            if (item != null && !item.isBlank()) {
                cleaned.add(item.trim().replace(";", ","));
            }
        }
        return String.join(";", cleaned);
    }

    public List<String> decodeList(String serialized) {
        if (serialized == null || serialized.isBlank()) {
            return List.of();
        }
        String[] parts = serialized.split(";");
        List<String> list = new ArrayList<>();
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                list.add(trimmed);
            }
        }
        return Collections.unmodifiableList(list);
    }
}
