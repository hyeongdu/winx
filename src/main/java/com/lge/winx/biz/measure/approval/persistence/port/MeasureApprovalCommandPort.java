package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;

public interface MeasureApprovalCommandPort {
    Long save(MeasureApprovalSaveCommand command);

    /**
     * 레벨 상향 승인 상세 저장 (measure_level_approval)
     */
    void saveLevelApprovalDetail(Long measureApprovalId, String fromMeasureLevelCode, String toMeasureLevelCode);
}
