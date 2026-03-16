package com.lge.winx.attachment.storage.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lge.winx.attachment.application.dto.GeneratedFileCommand;
import com.lge.winx.common.enums.AttachmentTypeCode;
import com.lge.winx.common.enums.FileTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.io.IOException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class GeneratedFileValidator {

    private final ObjectMapper objectMapper;

    /**
     * 서버 내부에서 생성한 파일을 저장하기 전에 최소 정책만 검증한다.
     *
     * <p>현재 구현 범위는 ARCHIVING JSON 저장 전용이다.
     * 사용자 업로드 검증을 대체하는 범용 validator 가 아니라,
     * 서버가 직접 생성한 JSON 스냅샷 파일을 안전하게 저장하기 위한 최소 검증기로 본다.
     */
    public void validate(GeneratedFileCommand command, AttachmentTypeCode attachmentTypeCode) {
        byte[] content = Optional.ofNullable(command.content()).orElse(new byte[0]);
        if (content.length == 0) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_REQUIRED);
        }
        if (content.length > attachmentTypeCode.getMaxFileSizeBytes()) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_FILE_SIZE_EXCEEDED);
        }

        String extension = extractExtension(command.originalFilename());
        FileTypeCode fileTypeCode = FileTypeCode.fromExtension(extension)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.ATTACHMENT_UNSUPPORTED_EXTENSION));

        if (!attachmentTypeCode.getAllowedFileTypes().contains(fileTypeCode)) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_UNSUPPORTED_EXTENSION);
        }

        // 현재는 ARCHIVING 에서 생성하는 JSON 파일만 저장 대상으로 허용한다.
        if (attachmentTypeCode != AttachmentTypeCode.ARCHIVING || fileTypeCode != FileTypeCode.JSON) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_TYPE_CODE_INVALID);
        }

        try {
            objectMapper.readTree(content);
        } catch (IOException e) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_INVALID_JSON);
        }
    }

    private String extractExtension(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_UNSUPPORTED_EXTENSION);
        }
        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == originalFilename.length() - 1) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_UNSUPPORTED_EXTENSION);
        }
        return originalFilename.substring(dotIndex + 1);
    }
}
