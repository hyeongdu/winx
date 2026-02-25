package com.lge.winx.biz.syslog.application.enums.businesscard;

import lombok.Getter;

/**
 * 사업 카드 시스템 로그 상세 구분 (log_detail / log_detail_en).
 * 생성/삭제: "사업 카드: 생성"
 * 수정: 여러 개 시 "사업 카드: 표시상태, 사업이름, 배경 이미지" 형태로 표시.
 */
@Getter
public enum SysLogBusinessCardDetailCode {

    CREATE("생성", "Create"),
    BIZ("사업", "Business"),
    DISPLAY_STATUS("표시상태", "Display Status"),
    NAME("사업이름", "Business Name"),
    BG_IMAGE("배경 이미지", "Background Image"),
    ;

    private final String displayName;
    private final String displayNameEn;

    SysLogBusinessCardDetailCode(String displayName, String displayNameEn) {
        this.displayName = displayName;
        this.displayNameEn = displayNameEn;
    }
}
