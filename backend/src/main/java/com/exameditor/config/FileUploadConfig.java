package com.exameditor.config;

import org.springframework.stereotype.Component;

import java.util.Set;

@Component
public class FileUploadConfig {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".png", ".jpg", ".jpeg", ".gif", ".webp",
            ".pdf", ".doc", ".docx",
            ".xls", ".xlsx",
            ".csv", ".txt"
    );

    private static final Set<String> BLOCKED_EXTENSIONS = Set.of(
            ".svg", ".html", ".htm", ".js", ".jsp", ".php",
            ".exe", ".bat", ".cmd", ".sh", ".ps1", ".vbs",
            ".jar", ".class", ".war"
    );

    public static boolean isAllowedExtension(String filename) {
        if (filename == null) return false;
        var lower = filename.toLowerCase();
        for (var ext : BLOCKED_EXTENSIONS) {
            if (lower.endsWith(ext)) return false;
        }
        for (var ext : ALLOWED_EXTENSIONS) {
            if (lower.endsWith(ext)) return true;
        }
        return false;
    }

    public static String getContentType(String filename) {
        if (filename == null) return "application/octet-stream";
        var lower = filename.toLowerCase();
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) return "image/jpeg";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".pdf")) return "application/pdf";
        if (lower.endsWith(".csv")) return "text/csv";
        if (lower.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }
}
