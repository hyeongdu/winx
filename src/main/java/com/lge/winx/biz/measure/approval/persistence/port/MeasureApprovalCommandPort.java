package com.lge.winx.biz.measure.approval.persistence.port;

import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import java.time.LocalDateTime;

public interface MeasureApprovalCommandPort {
    Long save(MeasureApprovalSaveCommand command);

    /**
     * 레벨 상향 승인 상세 저장 (measure_level_approval)
     */
    void saveLevelApprovalDetail(Long measureApprovalId, String fromMeasureLevelCode, String toMeasureLevelCode);

    /**
     * 승인자 등록 (measure_approver) — IL1 단일 승인: PMO에게 요청
     *
     * @return measure_approver.id
     */
    Long saveApproverForRequest(Long measureApprovalId, Long approverId, int approvalOrder, LocalDateTime requestedDate);

    /**
     * 승인 요청 이력 등록 (measure_approval_history)
     *
     * @return measure_approval_history.id
     */
    Long saveApprovalHistoryForRequest(Long measureApprovalId, Long measureApproverId, Long nodeMeasureId,
            String approvalTypeCode, String approvalLogTypeCode);

    /**
     * measure 로그 등록 (measure_log) — 레벨상향 승인 요청 등
     */
    void saveMeasureLogForApprovalRequest(Long nodeMeasureId, String measureLevelCode, String measureLogTargetCode,
            String measureLogTypeCode, Long refHistoryId);
}
