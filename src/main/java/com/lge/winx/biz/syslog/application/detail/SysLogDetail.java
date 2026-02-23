package com.lge.winx.biz.syslog.application.detail;

import lombok.Getter;

/**
 * 시스템 로그 고정 상세 문구 일괄 관리 (log_detail / log_detail_en).
 * 문구 변경 시 이 enum만 수정한다. 호출부에서는 enum만 넘기고 문자열을 직접 넘기지 않는다.
 */
@Getter
public enum SysLogDetail {

    // 사업 카드
    BUSINESS_CARD_BIZ("사업", "Business"),
    BUSINESS_CARD_NAME_UPDATE("사업명수정", "Business Name Update"),
    BUSINESS_CARD_BG_IMAGE_UPDATE("배경이미지 수정", "Background Image Update"),

    // Process (레벨은 파라미터로 전달)
    PROCESS_INFORMATION_FIELDS("Information Fields", "Information Fields"),
    PROCESS_TASK("Task", "Task"),
    PROCESS_POTENTIAL("Potential", "Potential"),
    PROCESS_FINANCIAL_EFFECT("Financial Effect", "Financial Effect"),
    PROCESS_IMPLEMENTATION("Implementation", "Implementation"),
    /** 레벨 + 이 접미사. 예: "IL2" + getDisplayName() → "IL2 레벨상향 요청 취소" */
    PROCESS_REQUEST_CANCEL_SUFFIX(" 레벨상향 요청 취소", " Level Up Request Cancel"),

    // Update(Act/Fc)
    UPDATE_ACT_FC_MEASURE("Measure", "Measure"),
    UPDATE_ACT_FC_TASK("Task", "Task"),
    UPDATE_ACT_FC_POTENTIAL("Potential", "Potential"),
    UPDATE_ACT_FC_INFORMATION_FIELDS("Information Fields", "Information Fields"),
    UPDATE_ACT_FC_TASK_OWNER("Task 담당자", "Task Owner"),

    // Monthly Submission
    MONTHLY_SUBMISSION_MEASURE("Measure", "Measure"),

    // My Approvals (레벨은 파라미터로 전달)
    /** 레벨 + 이 접미사. 예: "IL1" + getDisplayName() → "IL1 레벨상향" */
    LEVEL_UP_SUFFIX(" 레벨상향", " Level Up"),
    /** 레벨 + 이 접미사. 예: "IL2" + getDisplayName() → "IL2 Drop" */
    DROP_SUFFIX(" Drop", " Drop"),
    MY_APPROVALS_AUTHORITY_TRANSFER("권한 이관", "Authority Transfer"),
    /** 레벨 + 이 접미사. 예: "IL1" + getDisplayName() → "IL1 레벨상향 승인 취소" */
    LEVEL_UP_CANCEL_SUFFIX(" 레벨상향 승인 취소", " Level Up Approval Cancel"),

    // 권한 이관 신청
    AUTHORITY_TRANSFER_REQUEST("권한 이관", "Authority Transfer"),

    // Measure
    MEASURE_CREATE("Measure 생성", "Measure Create"),
    MEASURE_TYPE("Measure Type", "Measure Type"),
    MEASURE_ACCOUNT("Account", "Account"),
    MEASURE_FREQUENCY_RECURRING("Frequency: Recurring", "Frequency: Recurring"),
    MEASURE_STAFFING("Staffing", "Staffing"),
    MEASURE_DELETE("Measure", "Measure"),

    // User Information (고정 수정항목)
    USER_INFO_DEPARTMENT("부서", "Department"),

    // Setting
    SETTING_DEADLINE("마감일정", "Deadline"),
    SETTING_FREEZING("Freezing", "Freezing"),
    SETTING_DEADLINE_BASE_MONTH("마감 기준월", "Deadline Base Month"),
    SETTING_UNFREEZING("Unfreezing", "Unfreezing"),

    // Lookup Table
    LOOKUP_MEASURE_TYPE("Measure Type", "Measure Type"),
    LOOKUP_ACCOUNT("Account", "Account"),

    // Notice
    NOTICE_UPDATE("Notice", "Notice"),

    // FX Rate
    FX_RATE("FX Rate", "FX Rate"),

    // Target Upload
    TARGET_UPLOAD("Target Upload", "Target Upload"),

    // Report Download
    REPORT_FAVORITE("즐겨찾기", "Favorite"),
    REPORT_IL_STATUS("IL별 현황", "IL Status"),

    // FAQ
    FAQ_UPDATE("FAQ", "FAQ"),

    // 기본 정보 변경
    PROFILE_UPDATE("프로필", "Profile"),
    ;

    private final String displayName;
    private final String displayNameEn;

    SysLogDetail(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }
}
