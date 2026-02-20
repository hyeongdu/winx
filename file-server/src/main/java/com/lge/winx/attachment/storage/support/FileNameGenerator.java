package com.lge.winx.attachment.storage.support;

import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class FileNameGenerator {

    public String extractExtension(String originalFileName) {
        if (originalFileName == null) {
            return "";
        }
        int dotIndex = originalFileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == originalFileName.length() - 1) {
            return "";
        }
        return originalFileName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    public String generateStoredFileName(String extension) {
        if (extension == null || extension.isBlank()) {
            return UUID.randomUUID().toString();
        }
        return UUID.randomUUID() + "." + extension.toLowerCase(Locale.ROOT);
    }
}
