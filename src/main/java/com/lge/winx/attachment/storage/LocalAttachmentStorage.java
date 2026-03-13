package com.lge.winx.attachment.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LocalAttachmentStorage implements AttachmentStorage {

    private final Path storageRoot;

    public LocalAttachmentStorage(@Value("${app.file.storage-root:uploads/attachments}") String storageRoot) {
        this.storageRoot = Path.of(storageRoot).toAbsolutePath().normalize();
    }

    @Override
    public void save(InputStream inputStream, String relativePath) throws IOException {
        Path target = resolve(relativePath);
        Files.createDirectories(target.getParent());
        Files.copy(inputStream, target, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }

    @Override
    public void deleteQuietly(String relativePath) {
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException ignored) {
            // Best-effort cleanup after transactional failure.
        }
    }

    @Override
    public Path resolve(String relativePath) {
        return storageRoot.resolve(relativePath).normalize();
    }
}
