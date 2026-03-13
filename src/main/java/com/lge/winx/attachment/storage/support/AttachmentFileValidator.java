package com.lge.winx.attachment.storage.support;

import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.common.enums.FileTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.IOException;
import java.util.Locale;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * 첨부파일 업로드 정책을 검증합니다.
 *
 * <p>첨부 타입별 허용 확장자, 최대 크기, 요청 Content-Type, 실제 파일 시그니처를 함께 확인합니다.
 */
@Component
public class AttachmentFileValidator {

    public void validate(MultipartFile file, String extension, AttachmentTypeCode attachmentTypeCode) {
        if (file == null || file.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_REQUIRED);
        }

        FileTypeCode fileTypeCode = FileTypeCode.fromExtension(extension)
                .filter(attachmentTypeCode.getAllowedFileTypes()::contains)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_UNSUPPORTED_EXTENSION));

        if (file.getSize() > attachmentTypeCode.getMaxFileSizeBytes()) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_SIZE_EXCEEDED);
        }

        String declaredContentType = normalizeMime(file.getContentType());
        if (!fileTypeCode.matchesMimeType(declaredContentType)) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_UNSUPPORTED_CONTENT_TYPE);
        }

        FileTypeCode detectedType = detectFileType(readHeader(file))
                .filter(attachmentTypeCode.getAllowedFileTypes()::contains)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_SIGNATURE_MISMATCH));
        if (detectedType != fileTypeCode) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_SIGNATURE_MISMATCH);
        }
    }

    private byte[] readHeader(MultipartFile file) {
        try {
            byte[] bytes = file.getBytes();
            int length = Math.min(bytes.length, 16);
            byte[] header = new byte[length];
            System.arraycopy(bytes, 0, header, 0, length);
            return header;
        } catch (IOException e) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_READ_FAILED);
        }
    }

    private String normalizeMime(String mimeType) {
        if (mimeType == null) {
            return null;
        }
        return mimeType.toLowerCase(Locale.ROOT);
    }

    private Optional<FileTypeCode> detectFileType(byte[] header) {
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
        if (header.length < signature.length) {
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
