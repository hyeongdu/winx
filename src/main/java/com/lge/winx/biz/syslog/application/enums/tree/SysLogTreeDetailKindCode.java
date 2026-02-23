package com.lge.winx.biz.syslog.application.enums.tree;

import lombok.Getter;

/**
 * 시스템 로그 Tree 상세용 구분 (log_detail / log_detail_en 문구).
 * 생성/삭제: 노드생성(노드타입, 노드이름), 노드삭제(노드타입, 노드이름).
 * 수정: 노드명변경(노드타입, 노드이름), 노드이동, 노드복구, staffing.
 */
@Getter
public enum SysLogTreeDetailKindCode {

    NODE_CREATE("노드생성", "Node Create"),
    NODE_DELETE("노드삭제", "Node Delete"),
    NODE_NAME_CHANGE("노드명변경", "Node Name Change"),
    NODE_MOVE("노드이동", "Node Move"),
    NODE_RESTORE("노드복구", "Node Restore"),
    STAFFING("staffing", "staffing"),
    ;

    private final String displayName;
    private final String displayNameEn;

    SysLogTreeDetailKindCode(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }
}
