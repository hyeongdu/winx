package com.lge.winx.common.enums;

import lombok.Getter;

/**
 * 시스템 로그 메뉴 타입 코드 (com_code.group_code = 'system_log_menu_type_code').
 * system_log.system_log_menu_type_code 저장 시 사용.
 */
@Getter
public enum SystemLogMenuTypeCode {

    TREE("00", "Tree", "Tree"),
    BUSINESS_CARD("01", "사업 카드", "Business Card"),
    PROCESS("02", "Process", "Process"),
    UPDATE_ACT_FC("03", "Update(Act/Fc)", "Update(Act/Fc)"),
    MONTHLY_SUBMISSION("04", "Monthly Submission", "Monthly Submission"),
    MY_APPROVALS("05", "My Approvals", "My Approvals"),
    AUTHORITY_TRANSFER("06", "권한 이관 신청", "Authority Transfer Request"),
    MEASURE("07", "Measure List", "Measure List"),
    USER_INFORMATION("08", "User Information", "User Information"),
    SETTING("09", "Setting", "Setting"),
    LOOKUP_TABLE("10", "Lookup Table", "Lookup Table"),
    NOTICE("11", "Notice", "Notice"),
    FX_RATE("12", "FX Rate", "FX Rate"),
    TARGET_UPLOAD("13", "Target Upload", "Target Upload"),
    MASS_UPLOAD("14", "Mass Upload", "Mass Upload"),
    ARCHIVING("15", "Archiving", "Archiving"),
    REPORT_DOWNLOAD("16", "Report Download", "Report Download"),
    FAQ("17", "FAQ", "FAQ"),
    PROFILE("18", "기본 정보 변경", "Profile"),
    SUBMISSION_MONITORING("19", "Submission Monitoring", "Submission Monitoring"),
    SYSTEM("20", "System", "System"),
    ;

    private final String code;
    private final String name;
    private final String nameEn;

    SystemLogMenuTypeCode(String code, String name, String nameEn) {
        this.code = code;
        this.name = name;
        this.nameEn = nameEn;
    }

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
