package com.lge.winx.biz.measure.approval.application.port;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryItemDto;
import java.util.List;

/**
 * measure + level별 승인 이력 조회 Use Case (Application).
 * measureId와 level을 주면 해당 level에 대한 approval 이력을 반환.
 * 각 레벨에서 요청마다 쌓인 이력 전체 조회.
 */
public interface MeasureApprovalHistoryQueryUseCase {

    /**
     * measureId와 level(measureLevelCode)로 해당 레벨에 대한 approval 이력 전체 조회.
     * approvalLogTypeName은 lang에 따라 한글/영문 적용.
     *
     * @param nodeMeasureId       node_measure.id
     * @param measureLevelCode    measure_level_approval.from_measure_level_code (00~03)
     * @param lang                 다국어 (ko, en 등). approvalLogTypeName 적용에 사용
     * @return 해당 measure·레벨의 승인 이력 목록
     */
    List<ApprovalHistoryItemDto> getApprovalHistoryByMeasureAndLevel(Long nodeMeasureId,
                                                                     String measureLevelCode,
                                                                     String lang);
}
