package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 승인 로그 유형 코드 (com_code.group_code = 'approval_log_type_code').
 * 다국어: name(한글), nameEn(영문). lang 파라미터로 getDisplayName(lang) 호출 시 적용.
 */
@Getter
@RequiredArgsConstructor
public enum ComApprovalLogTypeCode {

    REQUEST("00", "요청", "Request"),
    APPROVED("01", "승인", "Approved"),
    CANCELLED("02", "요청 취소", "Cancelled"),
    RE_REVIEW("03", "재검토", "Re-review"),  // 반려 동일
    APPROVAL_CANCELLED("04", "승인 취소", "Approval Cancelled"),
    ;

    private static final String LANG_EN = "en";

    private final String code;
    private final String name;
    private final String nameEn;

    /**
     * lang에 따라 한글(name) 또는 영문(nameEn) 명칭 반환.
     * lang이 "en" 또는 "en-*"이고 nameEn 있으면 nameEn, 그 외 name.
     */
    public String getDisplayName(String lang) {
        if (lang != null && lang.toLowerCase().startsWith(LANG_EN) && nameEn != null && !nameEn.isBlank()) {
            return nameEn;
        }
        return name;
    }

    public static ComApprovalLogTypeCode fromCode(String code) {
        for (ComApprovalLogTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown approval_log_type_code: " + code);
    }

    /** 코드로 조회. 없으면 null (다국어 이름 조회 시 미지정 코드 대응) */
    public static ComApprovalLogTypeCode fromCodeOrNull(String code) {
        if (code == null || code.isBlank()) return null;
        for (ComApprovalLogTypeCode e : values()) {
            if (e.getCode().equals(code)) return e;
        }
        return null;
    }
}
