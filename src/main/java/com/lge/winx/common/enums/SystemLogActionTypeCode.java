package com.lge.winx.common.enums;

import lombok.Getter;

/**
 * 시스템 로그 액션 타입 코드 (com_code.group_code = 'system_log_action_type_code').
 * system_log.system_log_action_type_code 저장 시 사용.
 */
@Getter
public enum SystemLogActionTypeCode {

    LOGIN("00", "로그인"),
    LOGOUT("01", "로그아웃"),
    CREATE("02", "생성"),
    UPDATE("03", "수정"),
    DELETE("04", "삭제"),
    REQUEST("05", "요청"),
    APPROVE("06", "승인"),
    RECHECK("07", "재검토"),
    REQUEST_CANCEL("08", "요청 취소"),
    APPROVAL_CANCEL("09", "승인 취소"),
    ;

    private final String code;
    private final String name;

    SystemLogActionTypeCode(String code, String name) {
        this.code = code;
        this.name = name;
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
