package com.lge.winx.biz.syslog.application.enums.shared;

import lombok.Getter;

/**
 * 요청 타입 (Drop / 레벨 상향 / 권한 이관).
 * Process 요청·요청취소, My Approvals 승인취소 등 공통 log_detail 상세 표시용.
 */
@Getter
public enum ApprovalRequestTypeCode {

    DROP("Drop", "Drop"),
    LEVEL_UP("레벨 상향", "Level Up"),
    AUTHORITY_CHANGE("권한 이관", "Authority Transfer")
    ;

    private final String displayName;
    private final String displayNameEn;

    ApprovalRequestTypeCode(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }
}
