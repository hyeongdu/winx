package com.lge.winx.biz.syslog.application.enums.tree;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 시스템 로그 Tree 상세용 구분 (log_detail 문구).
 * 생성/삭제: 노드생성(노드타입, 노드이름), 노드삭제(노드타입, 노드이름).
 * 수정: 노드명변경(노드타입, 노드이름), 노드이동(노드타입, 노드이름), 노드복구(노드타입, 노드이름), staffing(노드타입, 노드이름).
 */
@Getter
@RequiredArgsConstructor
public enum SysLogTreeDetailKindCode {

    NODE_CREATE("노드생성"),
    NODE_DELETE("노드삭제"),
    NODE_NAME_CHANGE("노드명변경"),
    NODE_MOVE("노드이동"),
    NODE_RESTORE("노드복구"),
    STAFFING("staffing"),
    ;

    private final String displayName;
}
