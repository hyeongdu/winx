package com.lge.winx.attachment.storage.support;

import com.lge.winx.common.enums.FileTypeCode;
import com.lge.winx.common.enums.FileTypeGroup;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ImageContentValidator implements AttachmentContentValidator {

    @Override
    public boolean supports(FileTypeGroup group) {
        return group == FileTypeGroup.IMAGE;
    }

    @Override
    public Optional<FileTypeCode> detect(byte[] header, String originalFilename) {
        if (matches(header, new int[]{0xFF, 0xD8, 0xFF})) {
            return Optional.of(FileTypeCode.JPG);
        }
        if (matches(header, new int[]{0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A})) {
            return Optional.of(FileTypeCode.PNG);
        }
        if (header.length >= 12
                && header[0] == 'R'
                && header[1] == 'I'
                && header[2] == 'F'
                && header[3] == 'F'
                && header[8] == 'W'
                && header[9] == 'E'
                && header[10] == 'B'
                && header[11] == 'P') {
            return Optional.of(FileTypeCode.WEBP);
        }
        return Optional.empty();
    }

    private boolean matches(byte[] header, int[] signature) {
        if (header == null || header.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((header[i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
