package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApproverCommandUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelCodeQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelUpPort;
import com.lge.winx.biz.measure.approval.persistence.port.UserBusinessRoleQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lge.winx.common.enums.MeasureLogTypeCode;

/**
 * 승인자 승인/반려 처리 Service (ApproverCommand)
 * — drop / 권한이관 / level-up 별 처리, level-up은 application에서 레벨별 분기
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalApproverCommandService implements MeasureApprovalApproverCommandUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureLevelCodeQueryPort measureLevelCodeQueryPort;
    private final UserBusinessRoleQueryPort userBusinessRoleQueryPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureUpdateTimePort nodeMeasureUpdateTimePort;
    private final MeasureLevelUpPort measureLevelUpPort;

    @Override
    public void approveDrop(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processApprove(approvalId, userId, ComApprovalTypeCode.DROP.getCode());
        }
    }

    @Override
    public void rejectDrop(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processReject(approvalId, userId, ComApprovalTypeCode.DROP.getCode());
        }
    }

    @Override
    public void approveOwnerTransfer(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processApprove(approvalId, userId, ComApprovalTypeCode.PERMISSION_TRANSFER.getCode());
        }
    }

    @Override
    public void rejectOwnerTransfer(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processReject(approvalId, userId, ComApprovalTypeCode.PERMISSION_TRANSFER.getCode());
        }
    }

    @Override
    public void approveLevelUp(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        Long actualApproverIdLong = ContextInfoUtil.getContextMemberNoToLong();

        for (Long approvalId : request.getApprovalIdList()) {
            processApproveLevelUp(approvalId, userId, actualApproverIdLong, request.getComment());
        }
    }

    @Override
    public void rejectLevelUp(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        for (Long approvalId : request.getApprovalIdList()) {
            processRejectLevelUp(approvalId, userId);
        }
    }

    private void processApproveLevelUp(Long approvalId, String userId, Long actualApproverIdLong, String comment) {
        // 1. approval 조회 및 status = REQUEST 검증 (이중 결정 방지: 이미 승인/취소/재검토 등 처리된 건은 재처리 불가)
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: approval 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND);
                });
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            log.error("승인 불가: 이미 처리된 건(이중 결정 방지) userId={} approvalId={} status={}", userId, approvalId, approval.getApprovalStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }

        // 2. measure_level_approval 조회
        MeasureLevelApproval levelApproval = levelUpQueryPort.findLevelApprovalByMeasureApprovalId(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: measure_level_approval 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
                });

        Long nodeMeasureId = approval.getNodeMeasureId();
        if (nodeMeasureId == null) {
            log.error("승인 불가: nodeMeasureId 없음 userId={} approvalId={}", userId, approvalId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }

        // 3. measure 조회 및 is_active, 레벨 일치 검증
        NodeMeasureDto measure = measureLevelCodeQueryPort.getNodeMeasureById(nodeMeasureId)
                .orElseThrow(() -> {
                    log.error("승인 불가: measure 없음 userId={} approvalId={} nodeMeasureId={}", userId, approvalId, nodeMeasureId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND);
                });
        if (!Boolean.TRUE.equals(measure.getIsActive())) {
            log.error("승인 불가: measure 비활성 userId={} approvalId={} nodeMeasureId={}", userId, approvalId, nodeMeasureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }
        String fromCode = levelApproval.getFromMeasureLevelCode();
        String measureLevel = measure.getMeasureLevelCode() != null ? measure.getMeasureLevelCode() : "";
        if (!measureLevel.equals(fromCode)) {
            log.error("승인 불가: 레벨 불일치 userId={} approvalId={} measureLevel={} fromCode={}", userId, approvalId, measureLevel, fromCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }

        // 4. 현재 차례 승인자(REQUEST 상태 중 approval_order 최소) 조회 및 권한 검증 (PMO 대리 승인 또는 해당 measure 승인자)
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: REQUEST 상태 승인자 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
                });

        // PMO(role.code 05)면 대리 승인 가능
        boolean isPmo = userBusinessRoleQueryPort.findRoleCode(userId, measure.getNodeBusinessId())
                .filter(roleCode -> Role.PMO.getCode().equals(roleCode))
                .isPresent();
        // 현재 승인자가 승인 요청 시, 승인 대상자와 일치하는지 검증
        boolean isCurrentApprover = actualApproverIdLong != null && actualApproverIdLong.equals(currentApprover.getApproverId());

        if (!isPmo && !isCurrentApprover) {
            log.error("승인 불가: 권한 없음 userId={} approvalId={} currentApproverId={}", userId, approvalId, currentApprover.getApproverId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }

        // 5. measure_approver 승인 처리
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);

        // 6. 레벨별 분기: 순차 승인 시 다음 승인자 있으면 등록 + history/log/update_time, 없으면 최종 처리 + history/log
        String toLevelCode = levelApproval.getToMeasureLevelCode();
        LevelApprovalProcess process = LevelApprovalProcess.fromLevelCode(toLevelCode);
        Integer order = currentApprover.getApprovalOrder();
        if (order == null) {
            log.error("승인 불가: 현재 승인자 approval_order 없음 userId={} approvalId={} approverId={}", userId, approvalId, currentApprover.getId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        int currentOrder = order;
        Optional<Long> nextApproverId = (process != null && process.isSequential())
                ? process.getNextApproverId(measure, currentOrder)
                : Optional.empty();

        if (nextApproverId.isPresent()) {
            // IL2 순차 & 마지막 승인 아님: measure_approver insert, history, log, node_measure_update_time
            measureApprovalCommandPort.saveApproverForRequest(approvalId, nextApproverId.get(), currentOrder + 1);
            approvalHistoryLogService.recordHistoryAndLog(
                    approvalId, currentApprover.getId(), nodeMeasureId,
                    ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalLogTypeCode.APPROVED.getCode(),
                    levelApproval.getToMeasureLevelCode(), ComMeasureLogTargetCode.APPROVAL.getCode(),
                    MeasureLogTypeCode.LEVEL_UP_APPROVED.getCode(), comment);
            nodeMeasureUpdateTimePort.updateTime(nodeMeasureId);
        } else {
            // 최종 승인 (단일 또는 IL2 마지막): history, log, measure_approval update
            approvalHistoryLogService.recordHistoryAndLog(
                    approvalId, currentApprover.getId(), nodeMeasureId,
                    ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalLogTypeCode.APPROVED.getCode(),
                    levelApproval.getToMeasureLevelCode(), ComMeasureLogTargetCode.APPROVAL.getCode(),
                    MeasureLogTypeCode.LEVEL_UP_APPROVED.getCode(), comment);
            // 레벨 상향 최종 승인: measure_approval 완료 + measure 레벨 상승 요청
            doFinalApprovalForLevelUp(approvalId, nodeMeasureId, levelApproval);
        }
    }

    /** 레벨 상향 최종 승인: measure_approval 완료 + measure 레벨 상승 요청. PLAN→02 승인 시 IMPLEMENTATION 데이터 입력 요청 추가. */
    private void doFinalApprovalForLevelUp(Long approvalId, Long nodeMeasureId, MeasureLevelApproval levelApproval) {
        measureApprovalCommandPort.updateApprovalAsApproved(approvalId);
        String toMeasureLevelCode = levelApproval.getToMeasureLevelCode();
        measureLevelUpPort.requestLevelUp(nodeMeasureId, toMeasureLevelCode);
        if (MeasureLevelCode.IMPLEMENTATION.getCode().equals(toMeasureLevelCode)) {
            measureLevelUpPort.requestImplementationDataInput(nodeMeasureId);
        }
    }

    private void processApprove(Long approvalId, String userId, String approvalType) {
        // TODO: measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT
        log.debug("approve approvalId={} approverId={} type={}", approvalId, userId, approvalType);
    }

    private void processReject(Long approvalId, String userId, String approvalType) {
        // TODO: measure_approver 상태 변경, measure_approval 상태 변경, measure_approval_history INSERT
        log.debug("reject approvalId={} approverId={} type={}", approvalId, userId, approvalType);
    }

    private void processRejectLevelUp(Long approvalId, String approverId) {
        // approval 조회 및 status = REQUEST 검증 (이중 결정 방지)
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND));
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            log.error("반려 불가: 이미 처리된 건(이중 결정 방지) approvalId={} status={}", approvalId, approval.getApprovalStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }
        // TODO: 레벨별 분기 후 반려 처리 (measure_approver/measure_approval 상태 변경, history/log 등)
        log.debug("rejectLevelUp approvalId={} approverId={}", approvalId, approverId);
    }
}
