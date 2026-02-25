package com.lge.winx.biz.syslog.application.enums.updateactfc;

import lombok.Getter;

/**
 * Update(Act/Fc) 생성/수정/삭제 시 상세 항목 (Task / Information Fields / Potential).
 * log_detail 상세 표시용. 한 번에 하나만 선택.
 */
@Getter
public enum UpdateActFcDetailCode {

    TASK("Task", "Task"),
    INFORMATION_FIELDS("Information Fields", "Information Fields"),
    POTENTIAL("Potential", "Potential"),
    ;

    private final String displayName;
    private final String displayNameEn;

    UpdateActFcDetailCode(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }
}
