package com.lge.winx.biz.syslog.application.enums.setting;

import lombok.Getter;

/**
 * Setting 메뉴 수정/삭제 시 상세에 기록할 설정값.
 * log_detail / log_detail_en 표시용.
 */
@Getter
public enum SettingDetailCode {

    DEADLINE_SCHEDULE("마감일정", "Deadline Schedule"),
    FREEZING("Freezing", "Freezing"),
    UNFREEZING("Unfreezing", "Unfreezing"),
    DEADLINE_BASE_MONTH("마감 기준월", "Deadline Base Month"),
    ;

    private final String displayName;
    private final String displayNameEn;

    SettingDetailCode(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }
}
