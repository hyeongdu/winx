package com.lge.winx.attachment.storage.adapter;

import com.lge.winx.attachment.application.port.out.FileStoragePort;
import com.lge.winx.attachment.config.FileStorageProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
@RequiredArgsConstructor
public class LocalFileStorageAdapter implements FileStoragePort {

    private final FileStorageProperties fileStorageProperties;

    @Override
    public String save(String relativeKey, MultipartFile file) throws IOException {
        Path root = Paths.get(fileStorageProperties.getStorageRoot()).normalize().toAbsolutePath();
        Path target = root.resolve(relativeKey).normalize();
        Files.createDirectories(target.getParent());
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        return relativeKey;
    }

    @Override
    public Resource loadAsResource(String relativeKey) {
        Path root = Paths.get(fileStorageProperties.getStorageRoot()).normalize().toAbsolutePath();
        Path target = root.resolve(relativeKey).normalize();
        return new FileSystemResource(target);
    }

    @Override
    public void delete(String relativeKey) {
        Path root = Paths.get(fileStorageProperties.getStorageRoot()).normalize().toAbsolutePath();
        Path target = root.resolve(relativeKey).normalize();
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // Soft-delete is source of truth. Physical delete failure is non-blocking in current phase.
        }
    }
}
