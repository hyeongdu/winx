package com.lge.winx.attachment.application.port.out;

import java.io.IOException;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface FileStoragePort {

    String save(String relativeKey, MultipartFile file) throws IOException;

    Resource loadAsResource(String relativeKey);

    void delete(String relativeKey);
}
