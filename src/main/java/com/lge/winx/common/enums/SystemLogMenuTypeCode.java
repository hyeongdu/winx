package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 시스템 로그 메뉴 타입 코드 (com_code.group_code = 'system_log_menu_type_code').
 * system_log.system_log_menu_type_code 저장 시 사용.
 */
@Getter
@RequiredArgsConstructor
public enum SystemLogMenuTypeCode {

    TREE("00", "Tree"),
    BUSINESS_CARD("01", "사업 카드"),
    PROCESS("02", "Process"),
    UPDATE_ACT_FC("03", "Update(Act/Fc)"),
    MONTHLY_SUBMISSION("04", "Monthly Submission"),
    MY_APPROVALS("05", "My Approvals"),
    AUTHORITY_TRANSFER("06", "권한 이관 신청"),
    MEASURE("07", "Measure"),
    USER_INFORMATION("08", "User Information"),
    SETTING("09", "Setting"),
    LOOKUP_TABLE("10", "Lookup Table"),
    NOTICE("11", "Notice"),
    FX_RATE("12", "FX Rate"),
    TARGET_UPLOAD("13", "Target Upload"),
    MASS_UPLOAD("14", "Mass Upload"),
    ARCHIVING("15", "Archiving"),
    REPORT_DOWNLOAD("16", "Report Download"),
    FAQ("17", "FAQ"),
    PROFILE("18", "기본 정보 변경"),
    SUBMISSION_MONITORING("19", "Submission Monitoring"),
    SYSTEM("20", "System"),
    ;

    /** DB/com_code에 저장하는 코드 값 */
    private final String code;
    private final String name;

    public static SystemLogMenuTypeCode fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        for (SystemLogMenuTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown system_log_menu_type_code: " + code);
    }
}
