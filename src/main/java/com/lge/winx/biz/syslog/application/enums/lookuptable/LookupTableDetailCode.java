package com.lge.winx.biz.syslog.application.enums.lookuptable;

import lombok.Getter;

/**
 * Lookup Table 메뉴 생성/수정/삭제 시 상세에 기록할 Lookup 항목명.
 * log_detail / log_detail_en 표시용.
 */
@Getter
public enum LookupTableDetailCode {

    ACCOUNT("Account", "Account"),
    MEASURE_TYPE("Measure Type", "Measure Type"),
    FREQUENCY("Frequency", "Frequency"),
    CUSTOMIZED("Customized", "Customized"),
    ;

    private final String displayName;
    private final String displayNameEn;

    LookupTableDetailCode(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }
}
