package com.lge.winx.biz.syslog.application.enums.tree;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 시스템 로그 Tree 상세용 노드 타입 (log_detail 문구).
 * 문구 변경 시 enum만 수정하면 된다.
 */
@Getter
@RequiredArgsConstructor
public enum SysLogTreeNodeTypeCode {

    MODULE("Module"),
    WORKSTREAM("Workstream"),
    PROJECT("Project"),
    INITIATIVE("Initiative"),
    MEASURE("Measure"),
    ;

    private final String displayName;

    /** log_detail_en용. 노드타입은 한/영 동일 */
    public String getDisplayNameEn() {
        return displayName;
    }
}
