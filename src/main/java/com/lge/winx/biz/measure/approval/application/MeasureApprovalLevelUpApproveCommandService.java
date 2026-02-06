package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.application.dto.NodeMeasureDto;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpApproveUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelCodeQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelUpRequestUseCase;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.account.user.enums.Role;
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
    private final MeasureLevelCodeQueryPort measureLevelCodeQueryPort;
    private final UserBusinessQueryPort userBusinessQueryPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureUpdateTimePort nodeMeasureUpdateTimePort;
    private final MeasureLevelUpRequestUseCase measureLevelUpRequestUseCase;

    @Override
    public void execute(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        Long actualApproverIdLong = ContextInfoUtil.getContextMemberNoToLong();

        // 1) 검증만 수행하고 검증된 컨텍스트 수집
        List<ValidatedLevelUpContext> contexts = new ArrayList<>();
        for (Long approvalId : request.getApprovalIdList()) {
            contexts.add(validateAndGetContext(approvalId, userId, actualApproverIdLong));
        }
        // 2) 검증 생략, 처리만 수행
        for (ValidatedLevelUpContext context : contexts) {
            processApproveLevelUpWithContext(context, actualApproverIdLong, request.getComment());
        }
    }

    public void validateForApproveLevelUp(Long approvalId, String userId, Long actualApproverIdLong) {
        validateAndGetContext(approvalId, userId, actualApproverIdLong);
    }

    /** 검증만 수행하고, 처리에 필요한 컨텍스트 반환. */
    private ValidatedLevelUpContext validateAndGetContext(Long approvalId, String userId, Long actualApproverIdLong) {
        // 승인 건(measure_approval) 존재·REQUEST 상태·레벨상향 상세(measure_level_approval) 검증
        ApprovalAndLevel approvalAndLevel = validateApprovalAndGetLevelApproval(approvalId, userId);
        // 대상 Measure 존재·활성·현재 레벨이 요청의 from 레벨과 일치하는지 검증
        NodeMeasureDto measure = getMeasureAndValidateLevel(approvalAndLevel.approval(), approvalAndLevel.levelApproval(), userId);
        // 현재 차례 승인자 조회 후, 실제 요청자가 PMO/ADMIN이거나 해당 차례 승인자인지 검증
        MeasureApprover currentApprover = getCurrentApproverAndValidatePermission(approvalId, measure, userId, actualApproverIdLong);
        return new ValidatedLevelUpContext(approvalAndLevel.approval(), approvalAndLevel.levelApproval(), measure, currentApprover);
    }

    /** 검증 없이 처리만 수행. 호출 전 validateAndGetContext로 검증된 컨텍스트를 넘겨야 함. */
    private void processApproveLevelUpWithContext(ValidatedLevelUpContext context, Long actualApproverIdLong, String comment) {
        MeasureApproval approval = context.approval();
        MeasureLevelApproval levelApproval = context.levelApproval();
        NodeMeasureDto measure = context.measure();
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
            NodeMeasureDto measure,
            MeasureApprover currentApprover) {}

    private ApprovalAndLevel validateApprovalAndGetLevelApproval(Long approvalId, String userId) {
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
        return new ApprovalAndLevel(approval, levelApproval);
    }

    private NodeMeasureDto getMeasureAndValidateLevel(MeasureApproval approval, MeasureLevelApproval levelApproval, String userId) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        if (nodeMeasureId == null) {
            log.error("승인 불가: nodeMeasureId 없음 userId={} approvalId={}", userId, approval.getId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }
        NodeMeasureDto measure = measureLevelCodeQueryPort.getNodeMeasureById(nodeMeasureId)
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

    private MeasureApprover getCurrentApproverAndValidatePermission(Long approvalId, NodeMeasureDto measure, String userId, Long actualApproverIdLong) {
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
                                          NodeMeasureDto measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        completeApprovalAndRequestLevelUp(approval.getId(), nodeMeasureId, levelApproval.getToMeasureLevelCode());
    }

    private void processApproveLevelUpIl2(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                          NodeMeasureDto measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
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
                                         NodeMeasureDto measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        completeApprovalAndRequestLevelUp(approval.getId(), nodeMeasureId, levelApproval.getToMeasureLevelCode());
    }

    private void processApproveLevelUpIl4(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                         NodeMeasureDto measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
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
