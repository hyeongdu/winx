package com.lge.winx.attachment.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

public interface AttachmentStorage {
    void save(InputStream inputStream, String relativePath) throws IOException;

    void deleteQuietly(String relativePath);

    Path resolve(String relativePath);
}
