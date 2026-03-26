package com.lge.winx.biz.measure.approval.application.component;

import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.measurelog.persistence.port.MeasureLogCommandPort;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.MeasureLogTypeCode;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * 승인 관련 행위(요청/승인/반려/취소 등) 발생 시 measure_approval_history + measure_log 기록.
 * API와 직접 연동되지 않고 approval application 내부에서만 사용하는 공통 컴포넌트.
 */
@Component
@RequiredArgsConstructor
public class ApprovalHistoryLogRecorder {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureLogCommandPort measureLogCommandPort;

    /**
     * 권한 이관 승인 요청(REQUEST) 시 이력 및 로그 기록.
     *
     * @param measureLevelCodeAtLog 로그 시점 measure의 레벨 상태 (measure_level_code)
     */
    public void recordOwnerTransferRequestHistoryAndLog(
            Long measureApprovalId,
            Long measureApproverId,
            Long nodeMeasureId,
            String measureLevelCodeAtLog,
            String comment) {
        recordHistoryAndLog(
                measureApprovalId, measureApproverId, nodeMeasureId,
                ComApprovalTypeCode.AUTHORITY_TRANSFER.getCode(), ComApprovalLogTypeCode.REQUEST.getCode(),
                measureLevelCodeAtLog, ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.TRANSFER_REQUEST.getCode(), comment);
    }

    /**
     * 폐기(Drop) 승인 요청(REQUEST) 시 이력 및 로그 기록.
     *
     * @param measureLevelCodeAtLog 로그 시점 measure의 레벨 상태 (measure_level_code)
     */
    public void recordDropRequestHistoryAndLog(
            Long measureApprovalId,
            Long measureApproverId,
            Long nodeMeasureId,
            String measureLevelCodeAtLog,
            String comment) {
        recordHistoryAndLog(
                measureApprovalId, measureApproverId, nodeMeasureId,
                ComApprovalTypeCode.DROP.getCode(),
                ComApprovalLogTypeCode.REQUEST.getCode(),
                measureLevelCodeAtLog, ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.DROP_REQUEST.getCode(), comment);
    }

    /**
     * 레벨 상향 승인 요청(REQUEST) 시 이력 및 로그 기록.
     * measure_log에는 로그가 쌓일 때의 measure 레벨(measureLevelCodeAtLog)을 기록.
     *
     * @param measureLevelCodeAtLog 로그 시점 measure의 레벨 상태 (measure_level_code)
     */
    public void recordLevelUpRequestHistoryAndLog(
            Long measureApprovalId,
            Long measureApproverId,
            Long nodeMeasureId,
            String measureLevelCodeAtLog,
            String comment) {
        recordHistoryAndLog(
                measureApprovalId, measureApproverId, nodeMeasureId,
                ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalLogTypeCode.REQUEST.getCode(),
                measureLevelCodeAtLog, ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.LEVEL_UP_REQUEST.getCode(), comment);
    }

    /**
     * 승인 이력 및 measure 로그 기록.
     *
     * @param measureApproverId measure_approver.id (nullable, 취소 등 approver 없을 수 있음)
     * @param approvalTypeCode  승인 유형 (LEVEL_UP, DROP, PERMISSION_TRANSFER 등)
     * @param approvalLogTypeCode 이력 유형 (REQUEST, APPROVED, REJECTED, CANCELLED 등)
     * @param measureLevelCode  measure_log용 — 로그 시점 measure의 레벨 상태 (measure_level_code)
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
                measureLevelCode,
                approvalTypeCode, approvalLogTypeCode, comment);
        measureLogCommandPort.save(
                nodeMeasureId, measureLevelCode, measureLogTargetCode, measureLogTypeCode, historyId, null);
    }
}
