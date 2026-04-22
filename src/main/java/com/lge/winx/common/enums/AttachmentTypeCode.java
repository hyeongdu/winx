package com.lge.winx.common.enums;

import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Set;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 첨부파일 업무 구분 코드입니다.
 *
 * <p>{@code com_code.group_code = 'attachment_type_code'} 와 매핑되는 값이며,
 * 각 첨부 타입별로 허용 파일 형식과 최대 파일 크기 정책을 함께 관리합니다.
 */
@Getter
@RequiredArgsConstructor
public enum AttachmentTypeCode {

    /** 사업 카드 배경 이미지 */
    BUSINESS_CARD_IMAGE("01", "사업카드 이미지", "Business Card Image",
            2L * 1024 * 1024,
            Set.of(FileTypeCode.PNG, FileTypeCode.JPG, FileTypeCode.JPEG, FileTypeCode.WEBP)),

    /** Measure 가정 문서 */
    ASSUMPTION_OF_MEASURE("02", "Assumption of Measure", "Assumption of Measure",
            20L * 1024 * 1024,
            Set.of(FileTypeCode.PDF, FileTypeCode.PPT, FileTypeCode.PPTX, FileTypeCode.DOC, FileTypeCode.DOCX,
                    FileTypeCode.XLS, FileTypeCode.XLSX, FileTypeCode.PNG, FileTypeCode.ZIP)),

    /** 아카이빙 문서 */
    ARCHIVING("03", "Archiving", "Archiving",
            20L * 1024 * 1024,
            Set.of(FileTypeCode.JSON)),

    /** 공지사항 */
    NOTICE("04", "Notice", "Notice",
                          20L * 1024 * 1024,
                          Set.of(FileTypeCode.PDF, FileTypeCode.PPT, FileTypeCode.PPTX, FileTypeCode.DOC, FileTypeCode.DOCX,
                                 FileTypeCode.XLS, FileTypeCode.XLSX, FileTypeCode.PNG, FileTypeCode.ZIP)),
    ;

    /** com_code.code 에 저장되는 실제 코드 값 */
    private final String code;
    /** 한글 명칭 */
    private final String name;
    /** 영문 명칭 */
    private final String nameEn;
    /** 첨부 타입별 최대 허용 파일 크기(byte) */
    private final long maxFileSizeBytes;
    /** 첨부 타입별 허용 파일 형식 목록 */
    private final Set<FileTypeCode> allowedFileTypes;

    /**
     * DB 혹은 요청에서 받은 첨부 타입 코드값을 enum 으로 변환합니다.
     *
     * <p>값이 비어 있거나 지원하지 않는 코드면 전용 에러코드로 예외를 던집니다.
     */
    public static AttachmentTypeCode fromCode(String code) {
        if (code == null || code.isBlank()) {
            throw new CustomApiException(BaseErrorCode.ATTACHMENT_TYPE_CODE_INVALID);
        }
        for (AttachmentTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new CustomApiException(BaseErrorCode.ATTACHMENT_TYPE_CODE_INVALID);
    }
}