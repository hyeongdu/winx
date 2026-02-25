package com.lge.winx.biz.syslog.application.enums.process;

import lombok.Getter;

/**
 * Process 임시저장 시 저장 항목 (Identification / Detailing plan).
 * log_detail 상세 표시용.
 */
@Getter
public enum ProcessTemporarySaveDetailCode {

    IDENTIFICATION("Identification", "Identification"),
    DETAILING_PLAN("Detailing plan", "Detailing plan"),
    ;

    private final String displayName;
    private final String displayNameEn;

    ProcessTemporarySaveDetailCode(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }
}
