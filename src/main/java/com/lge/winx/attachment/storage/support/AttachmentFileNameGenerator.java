package com.lge.winx.attachment.storage.support;

import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Component;

@Component
public class AttachmentFileNameGenerator {

    public String generate(String originalFilename) {
        String extension = extractExtension(originalFilename);
        String uuid = UUID.randomUUID().toString();
        return extension.isEmpty() ? uuid : uuid + "." + extension;
    }

    public String extractExtension(String originalFilename) {
        if (originalFilename == null) {
            return "";
        }
        String sanitized = originalFilename.replace("\\", "/");
        int lastSlash = sanitized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? sanitized.substring(lastSlash + 1) : sanitized;
        int dotIndex = baseName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == baseName.length() - 1) {
            return "";
        }
        return baseName.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }
}
