package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 첨부파일 구분 코드 (com_code.group_code = 'attachment_type_code')
 */
@Getter
@RequiredArgsConstructor
public enum AttachmentTypeCode {

    BUSINESS_CARD_IMAGE("01", "사업카드 이미지", "Business Card Image"),
    ASSUMPTION_OF_MEASURE("02", "Assumption of Measure", "Assumption of Measure"),
    ARCHIVING("03", "Archiving", "Archiving"),
    ;

    private final String code;
    private final String name;
    private final String nameEn;

    public static AttachmentTypeCode fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        for (AttachmentTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown attachment_type_code: " + code);
    }
}
