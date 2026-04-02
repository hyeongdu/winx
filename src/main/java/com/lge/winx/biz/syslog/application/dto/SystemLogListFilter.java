package com.lge.winx.biz.syslog.application.dto;

import java.time.LocalDateTime;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 시스템 로그 목록 조회 필터.
 * 모든 필드 선택적(null이면 해당 조건 미적용).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SystemLogListFilter {

    /** Business ID (필수). node_business_id = value OR node_business_id IS NULL */
    private Long nodeBusinessId;
    /** 사용자 ID (reg_id와 매칭) */
    private String userId;
    /** Measure Tracking ID (node_measure.tracking_id, 부분 일치) */
    private String measureTrackingId;
    /** Measure Name (node_measure.name, 부분 일치) */
    private String measureName;
    /**
     * 통합 검색어: node_measure.name / tracking_id 부분 일치(LIKE), 이름 부분 일치 사용자는 Measure Owner·등록자(reg_id)로 매칭.
     * {@link com.lge.winx.biz.syslog.application.component.SystemLogListKeywordEnricher}에서 keywordOwnerIds를 채운 뒤 조회한다.
     */
    private String keyword;
    /** {@link com.lge.winx.account.user.persistence.port.UserQueryPort#findIdsByNameContaining(String)} 결과 (keyword 있을 때만) */
    private List<Long> keywordOwnerIds;
    /** 메뉴 타입 코드 (system_log_menu_type_code) */
    private String systemLogMenuTypeCode;
    /** 액션 타입 코드 (system_log_action_type_code) */
    private String systemLogActionTypeCode;
    /** reg_dtm 시작일 (이상) */
    private LocalDateTime regDtmStart;
    /** reg_dtm 종료일 (이하) */
    private LocalDateTime regDtmEnd;
}
