package org.coursework.client.document;

import java.util.ArrayList;
import java.util.List;

public record DocumentInfo(String storageKey, String filename, String format, long sizeBytes, String sha256, String status, String uploadedAt,
                           String documentType) {
    public boolean isPdf() {
        return "PDF".equalsIgnoreCase(format);
    }

    public boolean isImage() {
        return "JPG".equalsIgnoreCase(format) || "JPEG".equalsIgnoreCase(format) || "PNG".equalsIgnoreCase(format);
    }

    public String sizeText() {
        if (sizeBytes <= 0) return "";
        if (sizeBytes < 1024) return sizeBytes + " Б";
        if (sizeBytes < 1024 * 1024) return Math.round(sizeBytes / 1024.0) + " КБ";
        return String.format("%.1f МБ", sizeBytes / (1024.0 * 1024.0));
    }

    @Override
    public String toString() {
        List<String> parts = new ArrayList<>();
        parts.add(filename.isEmpty() ? storageKey : filename);
        if (!format.isEmpty()) parts.add(format);
        return String.join(", ", parts);
    }
}
