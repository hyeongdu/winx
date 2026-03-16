package com.lge.winx.attachment.storage.support;

import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.common.enums.FileTypeCode;
import com.lge.winx.common.enums.FileTypeGroup;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

/**
 * 첨부파일 업로드 정책을 검증합니다.
 *
 * <p>확장자, 최대 크기, 요청 Content-Type, 실제 파일 시그니처를 순서대로 확인합니다.
 */
@Component
public class AttachmentFileValidator {

    private final List<AttachmentContentValidator> contentValidators;
    private final FileHeaderReader fileHeaderReader;

    public AttachmentFileValidator(
            List<AttachmentContentValidator> contentValidators,
            FileHeaderReader fileHeaderReader
    ) {
        this.contentValidators = contentValidators;
        this.fileHeaderReader = fileHeaderReader;
    }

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

        validateMimeType(file, fileTypeCode);

        AttachmentContentValidator contentValidator = contentValidators.stream()
                .filter(validator -> validator.supports(fileTypeCode.getGroup()))
                .findFirst()
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_UNSUPPORTED_CONTENT_TYPE));

        FileTypeCode detectedType = contentValidator.detect(fileHeaderReader.read(file), file.getOriginalFilename())
                .filter(attachmentTypeCode.getAllowedFileTypes()::contains)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_SIGNATURE_MISMATCH));

        if (!fileTypeCode.isSameSignatureFamily(detectedType)) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_SIGNATURE_MISMATCH);
        }
    }

    private void validateMimeType(MultipartFile file, FileTypeCode fileTypeCode) {
        String declaredContentType = normalizeMime(file.getContentType());
        if (declaredContentType == null) {
            return;
        }

        // 이미지는 브라우저가 비교적 안정적으로 MIME 을 보내므로 엄격하게 확인한다.
        if (fileTypeCode.getGroup() == FileTypeGroup.IMAGE && !fileTypeCode.matchesMimeType(declaredContentType)) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_UNSUPPORTED_CONTENT_TYPE);
        }

        // 문서는 클라이언트 환경에 따라 MIME 이 흔들릴 수 있어 시그니처 검증을 우선한다.
    }

    private String normalizeMime(String mimeType) {
        if (mimeType == null) {
            return null;
        }
        return mimeType.toLowerCase(Locale.ROOT);
    }
}
