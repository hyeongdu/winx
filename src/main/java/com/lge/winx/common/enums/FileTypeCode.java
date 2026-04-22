package com.lge.winx.common.enums;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 서비스에서 사용하는 실제 파일 형식 목록입니다.
 *
 * <p>첨부 타입 정책은 {@link AttachmentTypeCode} 가 가지고 있고, 각 정책은 이 enum 조합으로
 * 어떤 확장자와 MIME 타입을 허용할지 정의합니다.
 */
@Getter
@RequiredArgsConstructor
public enum FileTypeCode {
    PNG("png", "image/png", FileTypeGroup.IMAGE),
    JPG("jpg", "image/jpeg", FileTypeGroup.IMAGE),
    JPEG("jpeg", "image/jpeg", FileTypeGroup.IMAGE),
    WEBP("webp", "image/webp", FileTypeGroup.IMAGE),
    PDF("pdf", "application/pdf", FileTypeGroup.DOCUMENT),
    PPT("ppt", "application/vnd.ms-powerpoint", FileTypeGroup.DOCUMENT),
    PPTX("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", FileTypeGroup.DOCUMENT),
    DOC("doc", "application/msword", FileTypeGroup.DOCUMENT),
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", FileTypeGroup.DOCUMENT),
    XLS("xls", "application/vnd.ms-excel", FileTypeGroup.DOCUMENT),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", FileTypeGroup.DOCUMENT),
    JSON("json", "application/json", FileTypeGroup.DATA),
    ZIP("zip", "application/zip", FileTypeGroup.DOCUMENT),
    ;

    /** 파일 확장자 */
    private final String extension;
    /** 업로드 요청의 Content-Type 과 비교하는 기준 MIME 타입 */
    private final String mimeType;
    /** 이미지/문서 같은 상위 파일 그룹 */
    private final FileTypeGroup group;

    /**
     * 확장자로 파일 타입을 찾습니다.
     */
    public static Optional<FileTypeCode> fromExtension(String extension) {
        if (extension == null || extension.isBlank()) {
            return Optional.empty();
        }
        String normalized = extension.toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(fileTypeCode -> fileTypeCode.extension.equals(normalized))
                .findFirst();
    }

    /**
     * 요청의 MIME 타입이 현재 파일 형식과 일치하는지 확인합니다.
     */
    public boolean matchesMimeType(String mimeType) {
        return mimeType != null && this.mimeType.equalsIgnoreCase(mimeType);
    }

    /**
     * 실제 파일 시그니처 관점에서 같은 계열인지 확인합니다.
     * jpg/jpeg 는 같은 JPEG 계열로 취급합니다.
     */
    public boolean isSameSignatureFamily(FileTypeCode other) {
        if (other == null) {
            return false;
        }
        if (this == other) {
            return true;
        }
        return isJpegFamily(this) && isJpegFamily(other);
    }

    private static boolean isJpegFamily(FileTypeCode typeCode) {
        return typeCode == JPG || typeCode == JPEG;
    }
}
