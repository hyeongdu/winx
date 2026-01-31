package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.MeasureLogCommandPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * 승인 관련 행위(요청/승인/반려/취소 등) 발생 시 measure_approval_history + measure_log 기록.
 * API와 직접 연동되지 않고 approval 내부에서만 사용.
 */
@Service
@RequiredArgsConstructor
public class MeasureApprovalHistoryLogCommandService {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureLogCommandPort measureLogCommandPort;

    /**
     * 승인 이력 및 measure 로그 기록.
     *
     * @param measureApproverId measure_approver.id (nullable, 취소 등 approver 없을 수 있음)
     * @param approvalTypeCode  승인 유형 (LEVEL_UP, DROP, PERMISSION_TRANSFER 등)
     * @param approvalLogTypeCode 이력 유형 (REQUEST, APPROVED, REJECTED, CANCELLED 등)
     * @param measureLevelCode  measure_log용 레벨 코드 (예: toMeasureLevelCode)
     * @param measureLogTargetCode measure_log 대상 (예: APPROVAL)
     * @param measureLogTypeCode measure_log 유형 (LEVEL_UP_REQUEST, LEVEL_UP_APPROVED 등)
     */
    public void recordHistoryAndLog(
            Long approvalId,
            Long measureApproverId,
            Long nodeMeasureId,
            String approvalTypeCode,
            String approvalLogTypeCode,
            String measureLevelCode,
            String measureLogTargetCode,
            String measureLogTypeCode,
            String comment) {
        Long historyId = measureApprovalCommandPort.saveApprovalHistoryForRequest(
                approvalId, measureApproverId, nodeMeasureId,
                approvalTypeCode, approvalLogTypeCode, comment);
        measureLogCommandPort.save(
                nodeMeasureId, measureLevelCode, measureLogTargetCode, measureLogTypeCode, historyId);
    }
}
