package com.lge.winx.attachment.storage;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class LocalAttachmentStorage implements AttachmentStorage {

    private final Path storageRoot;

    public LocalAttachmentStorage(@Value("${app.file.storage-root:/home/ubuntu/winx_be/attachments}") String storageRoot) {
        this.storageRoot = Path.of(storageRoot).toAbsolutePath().normalize();
    }

    @Override
    public void save(InputStream inputStream, String relativePath) throws IOException {
        Path target = resolve(relativePath);
        log.info("Saving attachment file. storageRoot={}, relativePath={}, target={}",
                storageRoot, relativePath, target);
        Files.createDirectories(target.getParent());
        Files.copy(inputStream, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public void deleteQuietly(String relativePath) {
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (Exception e) {
            log.warn("Failed to delete attachment file. relativePath={}", relativePath, e);
        }
    }

    @Override
    public Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_INVALID_PATH);
        }

        Path resolved = storageRoot.resolve(relativePath).normalize();
        if (!resolved.startsWith(storageRoot)) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_INVALID_PATH);
        }
        return resolved;
    }
}
