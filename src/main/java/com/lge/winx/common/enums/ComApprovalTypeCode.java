package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 승인 유형 코드 (com_code.group_code = 'approval_type_code')
 */
@Getter
@RequiredArgsConstructor
public enum ComApprovalTypeCode {

    LEVEL_UP("00", "레벨 상향", "LEVEL UP"),
    DROP("01", "DROP", "DROP"),
    AUTHORITY_TRANSFER("02", "권한 이관", "AUTHORITY TRANSFER"),
    ;

    private final String code;
    private final String name;
    private final String nameEn;

    public static ComApprovalTypeCode fromCode(String code) {
        for (ComApprovalTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown approval_type_code: " + code);
    }
}
