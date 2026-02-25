package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryQueryResult;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprovalHistory;

import java.util.List;

/**
 * measure + level별 승인 이력 조회 Port (Persistence).
 * 조회 + 단순 매핑만 반환. 사용자 보강·역할 해석은 애플리케이션 서비스에서 수행.
 */
public interface MeasureApprovalHistoryQueryPort {

    /**
     * measureId와 level(from_measure_level_code)로 해당 레벨에 대한 approval 이력 조회(reg_dtm 순).
     * 반환값은 원시 행 목록 + 승인자 Map. DTO 보강(이름/직책/역할)은 호출 측에서 처리.
     *
     * @param nodeMeasureId       node_measure.id
     * @param fromMeasureLevelCode measure_level_approval.from_measure_level_code (00~03)
     * @return 이력 행 목록 + approverMap
     */
    ApprovalHistoryQueryResult findApprovalHistoryByMeasureIdAndFromLevel(Long nodeMeasureId,
                                                                          String fromMeasureLevelCode);

    List<MeasureApprovalHistory> findByIdIn(List<Long> ids);
}
