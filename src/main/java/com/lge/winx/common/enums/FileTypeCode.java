package com.lge.winx.common.enums;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 시스템에서 허용하는 실제 파일 형식 목록입니다.
 *
 * <p>첨부 타입별 정책은 {@link AttachmentTypeCode} 가 들고 있고, 각 정책은 이 enum 조합으로
 * 어떤 확장자와 MIME 타입을 허용할지 정의합니다.
 */
@Getter
@RequiredArgsConstructor
public enum FileTypeCode {
    PNG("png", "image/png", FileTypeGroup.IMAGE),
    JPG("jpg", "image/jpeg", FileTypeGroup.IMAGE),
    JPEG("jpeg", "image/jpeg", FileTypeGroup.IMAGE),
    WEBP("webp", "image/webp", FileTypeGroup.IMAGE),
    GIF("gif", "image/gif", FileTypeGroup.IMAGE),
    PDF("pdf", "application/pdf", FileTypeGroup.DOCUMENT),
    PPT("ppt", "application/vnd.ms-powerpoint", FileTypeGroup.DOCUMENT),
    PPTX("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", FileTypeGroup.DOCUMENT),
    DOC("doc", "application/msword", FileTypeGroup.DOCUMENT),
    DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", FileTypeGroup.DOCUMENT),
    XLS("xls", "application/vnd.ms-excel", FileTypeGroup.DOCUMENT),
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", FileTypeGroup.DOCUMENT),
    ;

    /** 소문자 기준 파일 확장자 */
    private final String extension;
    /** 업로드 요청의 Content-Type 과 비교할 표준 MIME 타입 */
    private final String mimeType;
    /** 이미지/문서 같은 상위 파일 그룹 */
    private final FileTypeGroup group;

    /**
     * 확장자로 파일 타입을 찾습니다.
     *
     * <p>확장자는 대소문자를 구분하지 않고 비교합니다. 값이 비어 있으면 빈 Optional 을 반환합니다.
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

    /** 업로드 요청이 선언한 MIME 타입이 현재 파일 형식과 일치하는지 확인합니다. */
    public boolean matchesMimeType(String mimeType) {
        return mimeType != null && this.mimeType.equalsIgnoreCase(mimeType);
    }
}