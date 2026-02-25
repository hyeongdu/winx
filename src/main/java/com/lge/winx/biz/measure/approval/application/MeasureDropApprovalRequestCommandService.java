package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureDropApprovalRequest;
import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.application.port.MeasureDropApprovalRequestUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.syslog.application.enums.shared.ApprovalRequestTypeCode;
import com.lge.winx.biz.syslog.application.port.ProcessRequestSystemLogUseCase;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Drop 승인 요청 UseCase 구현.
 * Drop 관련 조회·권한 검증 및 measure_approval/measure_drop_approval/measure_approver/히스토리 생성까지 수행.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureDropApprovalRequestCommandService implements MeasureDropApprovalRequestUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureQueryPort measureQueryPort;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;
    private final UserBusinessQueryPort userBusinessQueryPort;
    private final ProcessRequestSystemLogUseCase processRequestSystemLogUseCase;

    @Override
    public NodeMeasureResponse execute(CreateMeasureDropApprovalRequest request) {
        Long measureId = request.getMeasureId();
        NodeMeasure measure = measureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
        validateMeasureDropRequestPermission(measure);
        String requesterId = ContextInfoUtil.getContextUser().id();
        String dropReason = request.getDropReason();
        return executeDropApprovalRequest(measure, dropReason, requesterId);
    }

    /** DROP 승인 요청 1건 실행: measure_approval·measure_drop_approval·measure_approver·히스토리·update_time. */
    private NodeMeasureResponse executeDropApprovalRequest(NodeMeasure measure, String dropReason, String requesterId) {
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
        processRequestSystemLogUseCase.save(
                MeasureLevelCode.fromCode(measure.getMeasureLevelCode()),
                ApprovalRequestTypeCode.DROP,
                measure.getNodeBusinessId(),
                measure.getId());
        return NodeMeasureResponse.builder().nodeMeasureId(measure.getId()).build();
    }

    /** Drop 전용: IL0/IL4 불가, Measure Owner 또는 해당 사업 PMO·Admin만 요청 가능. */
    private void validateMeasureDropRequestPermission(NodeMeasure measure) {
        String levelCode = measure.getMeasureLevelCode();
        if (MeasureLevelCode.IL0.getCode().equals(levelCode) || MeasureLevelCode.IL4.getCode().equals(levelCode)) {
            log.warn("드롭 승인 요청 불가: measure 레벨이 IL0 또는 IL4임 measureId={}, measureLevelCode={}", measure.getId(), levelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DROP_NOT_ALLOWED_FOR_LEVEL);
        }
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (currentUserId != null && measure.getNodeBusinessId() != null) {
            boolean isPmoOrAdminOfBusiness = userBusinessQueryPort.findRoleCode(currentUserId, measure.getNodeBusinessId())
                    .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                    .isPresent();
            if (isPmoOrAdminOfBusiness) {
                return;
            }
        }
        log.warn("드롭 승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }
}
