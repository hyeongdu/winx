package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 승인자 승인/반려 공통 처리 Service (ApproverCommand).
 * DROP 전용 검증·흐름은 {@link MeasureApprovalDropApproveCommandService}, level-up 전용은
 * {@link MeasureApprovalLevelUpApproveCommandService} 등에서 처리. 여기서는 공통 process/toValidationErrorResponse 제공.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalApproverCommandService {

    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    /** DROP 승인 처리만 수행. 검증은 호출 전 {@link MeasureApprovalDropApproveCommandService} 등에서 수행. */
    public void processApprove(Long approvalId, String userId, String approvalType) {
        // TODO: measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT
        log.debug("approve approvalId={} approverId={} type={}", approvalId, userId, approvalType);
    }

    /** 검증 실패 건의 approvalId/nodeMeasureId/trackingId 응답 생성. DROP/권한이관 등에서 재사용. */
    public ApproverCommandValidationErrorResponse toValidationErrorResponse(Long approvalId) {
        Long nodeMeasureId = levelUpQueryPort.findApprovalById(approvalId)
                .map(MeasureApproval::getNodeMeasureId)
                .filter(Objects::nonNull)
                .orElse(null);
        String trackingId = nodeMeasureId != null
                ? nodeMeasureQueryPort.findById(nodeMeasureId)
                        .map(m -> m.getTrackingId())
                        .orElse(null)
                : null;
        return new ApproverCommandValidationErrorResponse(approvalId, nodeMeasureId, trackingId, false);
    }
}
