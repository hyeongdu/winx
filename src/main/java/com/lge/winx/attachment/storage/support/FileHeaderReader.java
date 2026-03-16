package com.lge.winx.attachment.storage.support;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.IOException;
import java.io.InputStream;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class FileHeaderReader {

    private static final int DEFAULT_HEADER_SIZE = 16;

    public byte[] read(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            byte[] buffer = inputStream.readNBytes(DEFAULT_HEADER_SIZE);
            return buffer != null ? buffer : new byte[0];
        } catch (IOException e) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_READ_FAILED);
        }
    }
}
