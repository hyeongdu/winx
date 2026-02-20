package com.lge.winx.attachment.domain.policy;

import com.lge.winx.attachment.config.FileStorageProperties;
import com.lge.winx.fileserver.shared.code.BaseErrorCode;
import com.lge.winx.fileserver.shared.exception.CustomApiException;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class AttachmentValidationPolicy {

    private static final Set<String> EXECUTABLE_EXTENSIONS = Set.of(
            "exe", "msi", "bat", "cmd", "com", "scr", "pif",
            "sh", "bash", "zsh", "ps1",
            "js", "vbs", "jar"
    );

    private final Set<String> allowedExtensions;
    private final int maxFileCount;

    public AttachmentValidationPolicy(FileStorageProperties properties) {
        List<String> configured = properties.getAllowedExtensions();
        this.allowedExtensions = new HashSet<>();
        if (configured != null) {
            configured.stream()
                    .filter(ext -> ext != null && !ext.isBlank())
                    .map(ext -> ext.toLowerCase(Locale.ROOT))
                    .forEach(allowedExtensions::add);
        }
        this.maxFileCount = properties.getMaxFileCount() == null ? 10 : properties.getMaxFileCount();
    }

    public void validateFileCount(int count) {
        if (count > maxFileCount) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_COUNT_EXCEEDED,
                    "최대 업로드 파일 개수는 " + maxFileCount + "개 입니다.");
        }
    }

    public void validateExtension(String extension) {
        String normalized = extension == null ? "" : extension.toLowerCase(Locale.ROOT);
        if (EXECUTABLE_EXTENSIONS.contains(normalized)) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_INVALID_EXTENSION,
                    "실행 가능한 파일 확장자는 허용되지 않습니다.");
        }
        if (!allowedExtensions.contains(normalized)) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_INVALID_EXTENSION,
                    "허용되지 않은 파일 확장자입니다.");
        }
    }
}
