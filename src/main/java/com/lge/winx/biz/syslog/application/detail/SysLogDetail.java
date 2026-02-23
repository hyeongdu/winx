package com.lge.winx.biz.syslog.application.detail;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 시스템 로그 고정 상세 문구 일괄 관리.
 * 문구 변경 시 이 enum만 수정한다. 호출부에서는 enum만 넘기고 문자열을 직접 넘기지 않는다.
 */
@Getter
@RequiredArgsConstructor
public enum SysLogDetail {

    // 사업 카드
    BUSINESS_CARD_BIZ("사업"),
    BUSINESS_CARD_NAME_UPDATE("사업명수정"),
    BUSINESS_CARD_BG_IMAGE_UPDATE("배경이미지 수정"),

    // Process (레벨은 파라미터로 전달)
    PROCESS_INFORMATION_FIELDS("Information Fields"),
    PROCESS_TASK("Task"),
    PROCESS_POTENTIAL("Potential"),
    PROCESS_FINANCIAL_EFFECT("Financial Effect"),
    PROCESS_IMPLEMENTATION("Implementation"),
    /** 레벨 + 이 접미사. 예: "IL2" + getDisplayName() → "IL2 레벨상향 요청 취소" */
    PROCESS_REQUEST_CANCEL_SUFFIX(" 레벨상향 요청 취소"),

    // Update(Act/Fc)
    UPDATE_ACT_FC_MEASURE("Measure"),
    UPDATE_ACT_FC_TASK("Task"),
    UPDATE_ACT_FC_POTENTIAL("Potential"),
    UPDATE_ACT_FC_INFORMATION_FIELDS("Information Fields"),
    UPDATE_ACT_FC_TASK_OWNER("Task 담당자"),

    // Monthly Submission
    MONTHLY_SUBMISSION_MEASURE("Measure"),

    // My Approvals (레벨은 파라미터로 전달)
    /** 레벨 + 이 접미사. 예: "IL1" + getDisplayName() → "IL1 레벨상향" */
    LEVEL_UP_SUFFIX(" 레벨상향"),
    /** 레벨 + 이 접미사. 예: "IL2" + getDisplayName() → "IL2 Drop" */
    DROP_SUFFIX(" Drop"),
    MY_APPROVALS_AUTHORITY_TRANSFER("권한 이관"),
    /** 레벨 + 이 접미사. 예: "IL1" + getDisplayName() → "IL1 레벨상향 승인 취소" */
    LEVEL_UP_CANCEL_SUFFIX(" 레벨상향 승인 취소"),

    // 권한 이관 신청
    AUTHORITY_TRANSFER_REQUEST("권한 이관"),

    // Measure
    MEASURE_CREATE("Measure 생성"),
    MEASURE_TYPE("Measure Type"),
    MEASURE_ACCOUNT("Account"),
    MEASURE_FREQUENCY_RECURRING("Frequency: Recurring"),
    MEASURE_STAFFING("Staffing"),
    MEASURE_DELETE("Measure"),

    // User Information (고정 수정항목)
    USER_INFO_DEPARTMENT("부서"),

    // Setting
    SETTING_DEADLINE("마감일정"),
    SETTING_FREEZING("Freezing"),
    SETTING_DEADLINE_BASE_MONTH("마감 기준월"),
    SETTING_UNFREEZING("Unfreezing"),

    // Lookup Table
    LOOKUP_MEASURE_TYPE("Measure Type"),
    LOOKUP_ACCOUNT("Account"),

    // Notice
    NOTICE_UPDATE("Notice"),

    // FX Rate
    FX_RATE("FX Rate"),

    // Target Upload
    TARGET_UPLOAD("Target Upload"),

    // §18 Report Download
    REPORT_FAVORITE("즐겨찾기"),
    REPORT_IL_STATUS("IL별 현황"),

    // FAQ
    FAQ_UPDATE("FAQ"),

    // 기본 정보 변경
    PROFILE_UPDATE("프로필"),
    ;

    private final String displayName;
}
