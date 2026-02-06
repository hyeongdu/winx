package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 승인 요청 생성 공통 Service (RequestCommand).
 * drop / transfer / level-up 세 흐름에서 공통으로 쓰는 실행만 제공. 각 타입별 로직은 Drop/Transfer/LevelUp Command 서비스에서 직접 구현.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalRequestCommandService {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;

    /**
     * Drop 승인 요청 1건 실행 (공통). 조회·권한 검증은 호출부(Drop Command 서비스)에서 수행.
     */
    public NodeMeasureResponse executeMeasureDropApprovalRequest(NodeMeasure measure, String dropReason, String requesterId) {
        Long pmoId = measure.getPmoId();
        if (pmoId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED);
        }
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measure.getId())
                .approvalTypeCode(ComApprovalTypeCode.DROP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(measure.getMeasureLevelCode())
                .requesterId(requesterId)
                .requestDate(AppClock.nowDateTime())
                .comment(dropReason)
                .requestCount(0)
                .regId(requesterId)
                .build();
        Long measureApprovalId = measureApprovalCommandPort.create(command);
        measureApprovalCommandPort.createDropDetail(measureApprovalId, dropReason);
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, pmoId, 1);
        approvalHistoryLogService.recordDropRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measure.getId(), measure.getMeasureLevelCode(), dropReason);
        measureUpdateTimePort.updateTime(measure.getId());
        return toNodeMeasureResponse(measure);
    }

    /** NodeMeasure → NodeMeasureResponse (drop 응답 등 공통) */
    private NodeMeasureResponse toNodeMeasureResponse(NodeMeasure measure) {
        return NodeMeasureResponse.builder()
                .nodeMeasureId(measure != null ? measure.getId() : null)
                .build();
    }

    /**
     * 권한 이관 승인 요청 1건 실행 (공통). 조회·권한 검증은 호출부(Transfer Command 서비스)에서 수행.
     */
    public void executeMeasureOwnerTransferApprovalRequest(NodeMeasure measure, Long toOwnerId, String comment, String requesterId) {
        Long pmoId = measure.getPmoId();
        if (pmoId == null) {
            throw new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED);
        }
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measure.getId())
                .approvalTypeCode(ComApprovalTypeCode.PERMISSION_TRANSFER.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(measure.getMeasureLevelCode())
                .requesterId(requesterId)
                .requestDate(AppClock.nowDateTime())
                .comment(comment)
                .requestCount(0)
                .regId(requesterId)
                .build();
        Long measureApprovalId = measureApprovalCommandPort.create(command);
        measureApprovalCommandPort.createOwnerTransferDetail(
                measureApprovalId, measure.getMeasureOwnerId(), toOwnerId, comment);
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, pmoId, 1);
        approvalHistoryLogService.recordOwnerTransferRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measure.getId(), measure.getMeasureLevelCode(), comment);
        measureUpdateTimePort.updateTime(measure.getId());
    }
}
