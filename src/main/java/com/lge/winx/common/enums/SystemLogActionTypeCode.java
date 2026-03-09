package com.lge.winx.common.enums;

import lombok.Getter;

/**
 * 시스템 로그 액션 타입 코드 (com_code.group_code = 'system_log_action_type_code').
 * system_log.system_log_action_type_code 저장 시 사용.
 * name: 로그 상세 등 표시용 한글, nameEn: 영문 표시용.
 */
@Getter
public enum SystemLogActionTypeCode {

    LOGIN("00", "로그인", "Login"),
    LOGOUT("01", "로그아웃", "Logout"),
    CREATE("02", "생성", "Create"),
    UPDATE("03", "수정", "Update"),
    DELETE("04", "삭제", "Delete"),
    REQUEST("05", "요청", "Request"),
    APPROVE("06", "승인", "Approve"),
    RECHECK("07", "재검토", "Recheck"),
    REQUEST_CANCEL("08", "요청 취소", "Request Cancel"),
    APPROVAL_CANCEL("09", "승인 취소", "Approval Cancel"),
    SUBMIT("10", "제출", "Submit"),
    TEMPORARY_SAVE("11", "임시저장", "Temporary Save"),
    EXCEL_DOWNLOAD("12", "엑셀다운로드", "Excel Download"),
    EXCEL_UPLOAD("13", "엑셀업로드", "Excel Upload"),
    DROP("14", "Drop", "Drop"),
    COMPLETED("15", "종료", "Completed"),
    ;

    private final String code;
    private final String name;
    private final String nameEn;

    SystemLogActionTypeCode(String code, String name, String nameEn) {
        this.code = code;
        this.name = name;
        this.nameEn = nameEn;
    }

    public static SystemLogActionTypeCode fromCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        for (SystemLogActionTypeCode e : values()) {
            if (e.getCode().equals(code)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Unknown system_log_action_type_code: " + code);
    }
}
