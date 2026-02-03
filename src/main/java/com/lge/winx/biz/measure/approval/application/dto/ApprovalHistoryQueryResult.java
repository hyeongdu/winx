package com.lge.winx.biz.measure.approval.application.dto;

import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 승인 이력 조회 Port 반환 타입.
 * 조회 + 단순 매핑 결과만 포함. 사용자 보강·역할 해석은 서비스에서 수행.
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalHistoryQueryResult {
    private List<ApprovalHistoryRowDto> rows;
    /** measure_approver_id → ApproverInfoDto (역할 해석용) */
    private Map<Long, ApproverInfoDto> approverMap;
}
