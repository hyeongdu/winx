package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpApproveUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelUpRequestUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.MeasureLogTypeCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 레벨상향 승인 UseCase 구현.
 * 레벨상향 승인 관련 검증·처리 로직 전부 보유. IL1~IL4 분기 및 공통 검증 포함.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalLevelUpApproveCommandService implements MeasureApprovalLevelUpApproveUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final UserBusinessQueryPort userBusinessQueryPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureUpdateTimePort nodeMeasureUpdateTimePort;
    private final MeasureLevelUpRequestUseCase measureLevelUpRequestUseCase;

    /**
     * 레벨상향 승인 일괄 처리.
     * 1단계: 모든 approvalId에 대해 검증만 수행하고, 통과한 건의 처리용 컨텍스트를 수집한다.
     * 2단계: 검증이 모두 끝난 뒤, 수집된 컨텍스트에 대해 레벨별(IL1~IL4) 승인 처리를 수행한다.
     * 검증 실패·처리 실패 건만 반환 리스트에 담는다.
     *
     * @param request approvalId 목록 및 코멘트
     * @return 검증/처리 실패 건 목록 (approvalId, nodeMeasureId, nodeMeasureTrackingId, success=false). 성공한 건은 포함하지 않음.
     */
    @Override
    public List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        Long actualApproverIdLong = ContextInfoUtil.getContextMemberNoToLong();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        List<ValidatedLevelUpContext> passedContexts = new ArrayList<>();

        // 1단계: 기본 검증만 모두 수행. 통과한 건은 컨텍스트로 저장, 실패한 건은 에러 목록에 추가.
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                ValidatedLevelUpContext context = validateAndGetContext(approvalId, userId, actualApproverIdLong);
                passedContexts.add(context);
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("레벨상향 승인 검증 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }

        // 2단계: 검증이 하나도 실패하지 않았을 때만 승인 처리 수행. 하나라도 에러가 있으면 process 진입 안 함.
        // process 내부에서 던지는 예외(CustomApiException 등)는 그대로 전파 → 트랜잭션 롤백 후 전역 핸들러에서 처리.
        if (validationErrors.isEmpty()) {
            for (ValidatedLevelUpContext context : passedContexts) {
                processApproveLevelUpWithContext(context, actualApproverIdLong, request.getComment());
            }
        }

        return validationErrors;
    }

    /** approvalId로 measureId/trackingId 조회해 검증 에러 DTO 생성 */
    private ApproverCommandValidationErrorResponse toValidationErrorResponse(Long approvalId) {
        Long nodeMeasureId = levelUpQueryPort.findApprovalById(approvalId)
                .map(MeasureApproval::getNodeMeasureId)
                .filter(Objects::nonNull)
                .orElse(null);
        String trackingId = nodeMeasureId != null
                ? nodeMeasureQueryPort.findById(nodeMeasureId)
                        .map(NodeMeasure::getTrackingId)
                        .orElse(null)
                : null;
        return new ApproverCommandValidationErrorResponse(approvalId, nodeMeasureId, trackingId, false);
    }

    public void validateForApproveLevelUp(Long approvalId, String userId, Long actualApproverIdLong) {
        validateAndGetContext(approvalId, userId, actualApproverIdLong);
    }

    /** 검증만 수행하고, 처리에 필요한 컨텍스트 반환. */
    private ValidatedLevelUpContext validateAndGetContext(Long approvalId, String userId, Long actualApproverIdLong) {
        // 승인 건(measure_approval) 존재·REQUEST 상태·레벨상향 상세(measure_level_approval)·approver 권한 검증
        ApprovalAndLevel approvalAndLevel = validateApprovalAndGetLevelApproval(approvalId, userId, actualApproverIdLong);
        // 대상 Measure 존재·활성·현재 레벨이 요청의 from 레벨과 일치하는지 검증
        NodeMeasure measure = getMeasureAndValidateLevel(approvalAndLevel.approval(), approvalAndLevel.levelApproval(), userId);
        // 현재 차례 승인자 조회 후, 실제 요청자가 PMO/ADMIN이거나 해당 차례 승인자인지 검증
        MeasureApprover currentApprover = getCurrentApproverAndValidatePermission(approvalId, measure, userId, actualApproverIdLong);
        return new ValidatedLevelUpContext(approvalAndLevel.approval(), approvalAndLevel.levelApproval(), measure, currentApprover);
    }

    /** 검증 없이 처리만 수행. 호출 전 validateAndGetContext로 검증된 컨텍스트를 넘겨야 함. */
    private void processApproveLevelUpWithContext(ValidatedLevelUpContext context, Long actualApproverIdLong, String comment) {
        MeasureApproval approval = context.approval();
        MeasureLevelApproval levelApproval = context.levelApproval();
        NodeMeasure measure = context.measure();
        MeasureApprover currentApprover = context.currentApprover();

        String toLevelCode = levelApproval.getToMeasureLevelCode();
        LevelApprovalProcess process = LevelApprovalProcess.fromLevelCode(toLevelCode);
        if (process == null) {
            log.error("승인 불가: 알 수 없는 toLevelCode approvalId={} toLevelCode={}", approval.getId(), toLevelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }
        switch (process) {
            case IL1 -> processApproveLevelUpIl1(approval, levelApproval, measure, currentApprover, actualApproverIdLong, comment);
            case IL2 -> processApproveLevelUpIl2(approval, levelApproval, measure, currentApprover, actualApproverIdLong, comment);
            case IL3 -> processApproveLevelUpIl3(approval, levelApproval, measure, currentApprover, actualApproverIdLong, comment);
            case IL4 -> processApproveLevelUpIl4(approval, levelApproval, measure, currentApprover, actualApproverIdLong, comment);
        }
    }

    private record ApprovalAndLevel(MeasureApproval approval, MeasureLevelApproval levelApproval) {}

    /** 검증 완료된 레벨상향 승인 처리용 컨텍스트. 검증 없이 처리만 할 때 사용. */
    private record ValidatedLevelUpContext(
            MeasureApproval approval,
            MeasureLevelApproval levelApproval,
            NodeMeasure measure,
            MeasureApprover currentApprover) {

    }

    /** 승인 건·레벨상향 상세·현재 승인자 및 권한(PMO/ADMIN 또는 해당 차례 승인자) 검증. */
    private ApprovalAndLevel validateApprovalAndGetLevelApproval(Long approvalId, String userId, Long actualApproverIdLong) {
        MeasureApproval approval = levelUpQueryPort.findApprovalById(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: approval 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_FOUND);
                });
        if (!ComApprovalStatusCode.REQUEST.getCode().equals(approval.getApprovalStatusCode())) {
            log.error("승인 불가: 이미 처리된 건(이중 결정 방지) userId={} approvalId={} status={}", userId, approvalId, approval.getApprovalStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_ALREADY_DECIDED);
        }
        MeasureLevelApproval levelApproval = levelUpQueryPort.findLevelApprovalByMeasureApprovalId(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: measure_level_approval 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
                });

        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: REQUEST 상태 승인자 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
                });
        if (!ComApprovalApproverStatusCode.REQUEST.getCode().equals(currentApprover.getApprovalApproverStatusCode())) {
            log.error("승인 불가: approver가 요청 상태가 아님 approvalId={} measureApproverId={} status={}",
                    approvalId, currentApprover.getId(), currentApprover.getApprovalApproverStatusCode());
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        Long nodeBusinessId = approval.getNodeMeasureId() != null
                ? nodeMeasureQueryPort.findById(approval.getNodeMeasureId()).map(NodeMeasure::getNodeBusinessId).orElse(null)
                : null;
        boolean isPmoOrAdmin = actualApproverIdLong != null && nodeBusinessId != null
                && userBusinessQueryPort.findRoleCode(actualApproverIdLong, nodeBusinessId)
                        .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                        .isPresent();
        boolean isCurrentApprover = actualApproverIdLong != null && actualApproverIdLong.equals(currentApprover.getApproverId());
        if (!isPmoOrAdmin && !isCurrentApprover) {
            log.error("승인 불가: 권한 없음 userId={} approvalId={} currentApproverId={}", userId, approvalId, currentApprover.getApproverId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }

        return new ApprovalAndLevel(approval, levelApproval);
    }

    private NodeMeasure getMeasureAndValidateLevel(MeasureApproval approval, MeasureLevelApproval levelApproval, String userId) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        if (nodeMeasureId == null) {
            log.error("승인 불가: nodeMeasureId 없음 userId={} approvalId={}", userId, approval.getId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> {
                    log.error("승인 불가: measure 없음 userId={} approvalId={} nodeMeasureId={}", userId, approval.getId(), nodeMeasureId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND);
                });
        if (!Boolean.TRUE.equals(measure.getIsActive())) {
            log.error("승인 불가: measure 비활성 userId={} approvalId={} nodeMeasureId={}", userId, approval.getId(), nodeMeasureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }
        String fromCode = levelApproval.getFromMeasureLevelCode();
        String measureLevel = measure.getMeasureLevelCode() != null ? measure.getMeasureLevelCode() : "";
        if (!measureLevel.equals(fromCode)) {
            log.error("승인 불가: 레벨 불일치 userId={} approvalId={} measureLevel={} fromCode={}", userId, approval.getId(), measureLevel, fromCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }
        return measure;
    }

    private MeasureApprover getCurrentApproverAndValidatePermission(Long approvalId, NodeMeasure measure, String userId, Long actualApproverIdLong) {
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: REQUEST 상태 승인자 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
                });
        boolean isPmoOrAdmin = actualApproverIdLong != null
                && userBusinessQueryPort.findRoleCode(actualApproverIdLong, measure.getNodeBusinessId())
                        .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                        .isPresent();
        boolean isCurrentApprover = actualApproverIdLong != null && actualApproverIdLong.equals(currentApprover.getApproverId());
        if (!isPmoOrAdmin && !isCurrentApprover) {
            log.error("승인 불가: 권한 없음 userId={} approvalId={} currentApproverId={}", userId, approvalId, currentApprover.getApproverId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }
        return currentApprover;
    }

    private void recordApprovalHistoryAndLog(Long approvalId, MeasureApprover currentApprover, Long nodeMeasureId,
                                            MeasureLevelApproval levelApproval, String comment) {
        approvalHistoryLogService.recordHistoryAndLog(
                approvalId, currentApprover.getId(), nodeMeasureId,
                ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalLogTypeCode.APPROVED.getCode(),
                levelApproval.getToMeasureLevelCode(), ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.LEVEL_UP_APPROVED.getCode(), comment);
    }

    private void processApproveLevelUpIl1(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                          NodeMeasure measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        completeApprovalAndRequestLevelUp(approval.getId(), nodeMeasureId, levelApproval.getToMeasureLevelCode());
    }

    private void processApproveLevelUpIl2(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                          NodeMeasure measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long approvalId = approval.getId();
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        LevelApprovalProcess process = LevelApprovalProcess.IL2;
        Integer order = currentApprover.getApprovalOrder();
        if (order == null) {
            log.error("승인 불가: approval_order 없음 approvalId={} approverId={}", approvalId, currentApprover.getId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        Optional<Long> nextApproverId = process.getNextApproverId(measure, order);
        if (nextApproverId.isPresent()) {
            measureApprovalCommandPort.saveApproverForRequest(approvalId, nextApproverId.get(), order + 1);
            recordApprovalHistoryAndLog(approvalId, currentApprover, nodeMeasureId, levelApproval, comment);
            nodeMeasureUpdateTimePort.updateTime(nodeMeasureId);
        } else {
            recordApprovalHistoryAndLog(approvalId, currentApprover, nodeMeasureId, levelApproval, comment);
            completeApprovalAndRequestLevelUp(approvalId, nodeMeasureId, levelApproval.getToMeasureLevelCode());
        }
    }

    private void processApproveLevelUpIl3(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                         NodeMeasure measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        completeApprovalAndRequestLevelUp(approval.getId(), nodeMeasureId, levelApproval.getToMeasureLevelCode());
    }

    private void processApproveLevelUpIl4(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                         NodeMeasure measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        completeApprovalAndRequestLevelUp(approval.getId(), nodeMeasureId, levelApproval.getToMeasureLevelCode());
    }

    private void completeApprovalAndRequestLevelUp(Long approvalId, Long nodeMeasureId, String toMeasureLevelCode) {
        measureApprovalCommandPort.updateApprovalAsApproved(approvalId);
        measureLevelUpRequestUseCase.requestLevelUp(nodeMeasureId, toMeasureLevelCode);
    }
}
