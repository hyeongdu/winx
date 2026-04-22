package com.lge.winx.attachment.storage.support;

import com.lge.winx.common.enums.FileTypeCode;
import com.lge.winx.common.enums.FileTypeGroup;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class DocumentContentValidator implements AttachmentContentValidator {

    @Override
    public boolean supports(FileTypeGroup group) {
        return group == FileTypeGroup.DOCUMENT;
    }

    @Override
    public Optional<FileTypeCode> detect(byte[] header, String originalFilename) {
        String lowerName = originalFilename == null ? "" : originalFilename.toLowerCase(Locale.ROOT);

        if (matches(header, new int[]{0x25, 0x50, 0x44, 0x46})) {
            return Optional.of(FileTypeCode.PDF);
        }

        if (matches(header, new int[]{0x50, 0x4B, 0x03, 0x04})) {
            if (lowerName.endsWith(".docx")) {
                return Optional.of(FileTypeCode.DOCX);
            }
            if (lowerName.endsWith(".xlsx")) {
                return Optional.of(FileTypeCode.XLSX);
            }
            if (lowerName.endsWith(".pptx")) {
                return Optional.of(FileTypeCode.PPTX);
            }
            if (lowerName.endsWith(".zip")) {
                return Optional.of(FileTypeCode.ZIP);
            }
        }

        if (matches(header, new int[]{0xD0, 0xCF, 0x11, 0xE0})) {
            if (lowerName.endsWith(".doc")) {
                return Optional.of(FileTypeCode.DOC);
            }
            if (lowerName.endsWith(".xls")) {
                return Optional.of(FileTypeCode.XLS);
            }
            if (lowerName.endsWith(".ppt")) {
                return Optional.of(FileTypeCode.PPT);
            }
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
