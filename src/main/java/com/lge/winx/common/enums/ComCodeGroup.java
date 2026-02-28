package com.lge.winx.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * com_group_code 테이블의 group_code 값 enum.
 * 한 곳에서만 관리해 DB/코드에서 그룹 코드가 바뀌어도 일괄 반영.
 */
@Getter
@RequiredArgsConstructor
public enum ComCodeGroup {

    APPROVAL_LOG_TYPE_CODE("approval_log_type_code"),
    APPROVAL_TYPE_CODE("approval_type_code"),
    APPROVAL_STATUS_CODE("approval_status_code"),
    APPROVAL_APPROVER_STATUS_CODE("approval_approver_status_code"),
    MEASURE_STATUS_CODE("measure_status_code"),
    MEASURE_CHANGE_TYPE_CODE("measure_change_type"),
    MEASURE_LOG_TYPE_CODE("measure_log_type_code"),
    MEASURE_LOG_TARGET_CODE("measure_log_target_code"),
    TASK_STATUS_CODE("task_status_code"),
    /** user.department_code 명칭 조회용 (com_code 테이블 분리 대비, DB 조인 대신 서비스에서 끼워넣기) */
    DEPARTMENT_CODE("department_code"),
    /** user.position_code 명칭 조회용 (com_code 테이블 분리 대비, DB 조인 대신 서비스에서 끼워넣기) */
    POSITION_CODE("position_code"),
    /** 시스템 로그 액션 타입 (system_log.system_log_action_type_code) */
    SYSTEM_LOG_ACTION_TYPE_CODE("system_log_action_type_code"),
    /** 시스템 로그 메뉴 타입 (system_log.system_log_menu_type_code) */
    SYSTEM_LOG_MENU_TYPE_CODE("system_log_menu_type_code"),
    /** 첨부파일 구분 코드 (attachment.attach_type_code) */
    ATTACHMENT_TYPE_CODE("attachment_type_code"),
    ;

    /** com_group_code.group_code / com_code.group_code 값 */
    private final String groupCode;
}
