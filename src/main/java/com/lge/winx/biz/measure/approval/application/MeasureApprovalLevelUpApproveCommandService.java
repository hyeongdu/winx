package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.alarm.application.dto.ApprovalCompleteAlarmNotifyCommand;
import com.lge.winx.biz.alarm.application.port.ApprovalCompleteAlarmNotifyUseCase;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandValidationErrorResponse;
import com.lge.winx.biz.measure.approval.application.component.ApprovalHistoryLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalMyApprovalsSystemLogRecorder;
import com.lge.winx.biz.measure.approval.application.component.ApprovalRequestMailSender;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalLevelUpApproveUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelUpRequestUseCase;
import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.measure.measurelog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApproval;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureApprover;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevelApproval;
import com.lge.winx.common.enums.ComApprovalApproverStatusCode;
import com.lge.winx.common.enums.ComApprovalLogTypeCode;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.ComMeasureLogTargetCode;
import com.lge.winx.common.enums.MeasureLevelCode;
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
 * 레벨상향 승인(LEVEL_UP) 일괄 처리 UseCase 구현체.
 * <p>
 * <b>역할</b>: 승인 건 검증 → 목표 레벨(toMeasureLevelCode)에 따른 IL1~IL4 분기 처리 →
 * 승인 완료 시 Measure 실제 레벨 반영, Owner 알림({@link ApprovalCompleteAlarmNotifyUseCase}), 승인 완료 메일(2.2).
 * </p>
 * <ul>
 *   <li><b>IL1</b>: PMO 단일 승인 → 즉시 승인 완료 + 레벨 반영</li>
 *   <li><b>IL2</b>: Controller → Module Leader → PMO 순차 승인 → 마지막 차례에서 승인 완료 + 레벨 반영</li>
 *   <li><b>IL3</b>: Controller → Module Leader 순차 승인 → 마지막 차례에서 승인 완료 + 레벨 반영</li>
 *   <li><b>IL4</b>: Controller 단일 승인 → 즉시 승인 완료 + 레벨 반영</li>
 * </ul>
 * <p>
 * <b>권한</b>: 해당 사업의 PMO/ADMIN 이거나, 현재 차례({@code measure_approver} REQUEST) 승인자여야 함.
 * </p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalLevelUpApproveCommandService implements MeasureApprovalLevelUpApproveUseCase {

    /** 승인 건·승인자 행 상태 갱신(승인 처리, 다음 순차 승인자 등록 등) */
    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    /** 레벨상향 승인 건·상세·현재 승인자 조회 */
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    /** Measure 조회(사업 ID, 활성·레벨 검증) */
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    /** PMO/ADMIN 여부 판별(승인 권한 우회) */
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    /** 승인 이력·시스템 로그 기록 */
    private final ApprovalHistoryLogRecorder approvalHistoryLogRecorder;
    /** My Approvals(05) system_log */
    private final ApprovalMyApprovalsSystemLogRecorder approvalMyApprovalsSystemLogRecorder;
    /** 순차 승인 중간 단계에서 Measure 수정 시각 갱신 */
    private final NodeMeasureUpdateTimePort nodeMeasureUpdateTimePort;
    /** 승인 완료 후 Measure 레벨 코드 실제 반영 */
    private final MeasureLevelUpRequestUseCase measureLevelUpRequestUseCase;
    /** 최종 승인 완료 시 Measure Owner 알림 적재 */
    private final ApprovalCompleteAlarmNotifyUseCase approvalCompleteAlarmNotifyUseCase;
    /** 최종 승인 완료 메일(2.2: To Owner, CC Controller·ML·PMO) */
    private final ApprovalRequestMailSender approvalRequestMailSender;

    /**
     * 레벨상향 승인 일괄 처리.
     * <p>
     * <b>1단계(검증)</b>: 요청된 모든 {@code approvalId}에 대해 검증만 수행.
     * 실패 시 해당 건만 {@link ApproverCommandValidationErrorResponse}로 수집하고, 성공 건은 {@link ValidatedLevelUpContext}로 보관.
     * </p>
     * <p>
     * <b>2단계(처리)</b>: <u>1단계에서 검증 실패가 하나도 없을 때만</u> 통과 건 전체에 대해 승인 처리 수행.
     * 1단계에서 한 건이라도 실패하면 2단계는 실행하지 않음(부분 승인 없음).
     * </p>
     * <p>
     * 2단계 처리 중 예외({@link CustomApiException} 등)는 그대로 전파되어 트랜잭션 롤백 후 전역 예외 핸들러에서 처리됨.
     * </p>
     *
     * @param request 승인 대상 {@code approvalId} 목록 및 승인 코멘트
     * @return 검증 실패 건만 담긴 목록(성공 건 미포함). 전부 성공 시 빈 리스트.
     */
    @Override
    public List<ApproverCommandValidationErrorResponse> execute(ApproverCommandRequest request) {
        String userId = ContextInfoUtil.getContextUser().id();
        Long actualApproverIdLong = ContextInfoUtil.getContextMemberNoToLong();
        List<ApproverCommandValidationErrorResponse> validationErrors = new ArrayList<>();
        List<ValidatedLevelUpContext> passedContexts = new ArrayList<>();

        // 1단계: 검증만 — 통과 시 컨텍스트 적재, 실패 시 에러 DTO만 적재(예외 삼킴)
        for (Long approvalId : request.getApprovalIdList()) {
            try {
                ValidatedLevelUpContext context = validateAndGetContext(approvalId, userId, actualApproverIdLong);
                passedContexts.add(context);
            } catch (Exception e) {
                validationErrors.add(toValidationErrorResponse(approvalId));
                log.warn("레벨상향 승인 검증 실패 approvalId={} cause={}", approvalId, e.getMessage());
            }
        }

        // 2단계: 검증 전부 통과 시에만 승인 처리 — 하나라도 실패하면 승인 로직 미진입
        if (validationErrors.isEmpty()) {
            for (ValidatedLevelUpContext context : passedContexts) {
                processApproveLevelUpWithContext(context, actualApproverIdLong, request.getComment());
            }
        }

        return validationErrors;
    }

    /**
     * 검증 실패 응답용 DTO 생성.
     * 프론트 구분용으로 {@code approvalId}, {@code nodeMeasureId}, {@code trackingId}를 가능한 범위에서 채움.
     */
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

    /**
     * 단건 승인 전 검증만 수행(외부에서 사전 체크용).
     * 통과 시 예외 없음, 실패 시 {@link CustomApiException} 발생.
     */
    public void validateForApproveLevelUp(Long approvalId, String userId, Long actualApproverIdLong) {
        validateAndGetContext(approvalId, userId, actualApproverIdLong);
    }

    /**
     * 승인 처리에 필요한 데이터를 모두 검증한 뒤 컨텍스트로 묶어 반환.
     * <ol>
     *   <li>승인 건·REQUEST 상태·레벨상향 상세·현재 승인자·PMO/ADMIN 또는 차례 승인자 권한</li>
     *   <li>Measure 존재·활성·{@code measure_level_code}가 {@code fromMeasureLevelCode}와 일치</li>
     *   <li>Measure 기준 사업에서 다시 한 번 PMO/ADMIN 또는 현재 승인자 권한 확인</li>
     * </ol>
     */
    private ValidatedLevelUpContext validateAndGetContext(Long approvalId, String userId, Long actualApproverIdLong) {
        ApprovalAndLevel approvalAndLevel = validateApprovalAndGetLevelApproval(approvalId, userId, actualApproverIdLong);
        NodeMeasure measure = getMeasureAndValidateLevel(approvalAndLevel.approval(), approvalAndLevel.levelApproval(), userId);
        MeasureApprover currentApprover = getCurrentApproverAndValidatePermission(approvalId, measure, userId, actualApproverIdLong);
        return new ValidatedLevelUpContext(approvalAndLevel.approval(), approvalAndLevel.levelApproval(), measure, currentApprover);
    }

    /**
     * {@code toMeasureLevelCode}에 해당하는 {@link LevelApprovalProcess}로 분기하여 승인 처리.
     * 검증은 호출 전에 완료된 컨텍스트만 전달할 것.
     */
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

    /** {@code measure_approval}과 연결된 {@code measure_level_approval} 묶음 */
    private record ApprovalAndLevel(MeasureApproval approval, MeasureLevelApproval levelApproval) {}

    /**
     * 검증 완료 후 승인 처리 단계에서만 사용하는 스냅샷.
     * {@link #approval}, {@link #levelApproval}, {@link #measure}, {@link #currentApprover}는 1단계 검증 시점 기준.
     */
    private record ValidatedLevelUpContext(
            MeasureApproval approval,
            MeasureLevelApproval levelApproval,
            NodeMeasure measure,
            MeasureApprover currentApprover) {

    }

    /**
     * 승인 건 및 1차 권한 검증.
     * <ul>
     *   <li>승인 건 존재, 상태 REQUEST</li>
     *   <li>{@code measure_level_approval} 존재</li>
     *   <li>현재 차례 승인자(REQUEST 상태, approval_order 기준) 존재 및 상태 일치</li>
     *   <li>호출자: 사업 기준 PMO/ADMIN 또는 위 승인자와 동일 사용자</li>
     * </ul>
     */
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
        boolean isPmoOrAdmin = userBusinessRoleResolver.isPmoOrAdmin(actualApproverIdLong, nodeBusinessId);
        boolean isCurrentApprover = actualApproverIdLong != null && actualApproverIdLong.equals(currentApprover.getApproverId());
        if (!isPmoOrAdmin && !isCurrentApprover) {
            log.error("승인 불가: 권한 없음 userId={} approvalId={} currentApproverId={}", userId, approvalId, currentApprover.getApproverId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }

        return new ApprovalAndLevel(approval, levelApproval);
    }

    /**
     * 대상 Measure 존재·활성 여부 및 승인 요청 시점의 from 레벨과 현재 Measure 레벨 일치 여부 검증.
     * 불일치 시 동시성/데이터 꼬임 가능성이 있어 승인 거부.
     */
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

    /**
     * Measure 소속 사업 기준으로 PMO/ADMIN 또는 현재 승인자 재검증.
     * ({@link #validateApprovalAndGetLevelApproval}에서 Measure 조회 전 사업 ID로 1차 검증한 뒤, 확정 Measure로 2차 확인)
     */
    private MeasureApprover getCurrentApproverAndValidatePermission(Long approvalId, NodeMeasure measure, String userId, Long actualApproverIdLong) {
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: REQUEST 상태 승인자 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
                });
        boolean isPmoOrAdmin = userBusinessRoleResolver.isPmoOrAdmin(actualApproverIdLong, measure.getNodeBusinessId());
        boolean isCurrentApprover = actualApproverIdLong != null && actualApproverIdLong.equals(currentApprover.getApproverId());
        if (!isPmoOrAdmin && !isCurrentApprover) {
            log.error("승인 불가: 권한 없음 userId={} approvalId={} currentApproverId={}", userId, approvalId, currentApprover.getApproverId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }
        return currentApprover;
    }

    /** 승인 이력 + 시스템 로그(레벨상향 승인 유형) 기록 */
    private void recordApprovalHistoryAndLog(Long approvalId, MeasureApprover currentApprover, Long nodeMeasureId,
                                            MeasureLevelApproval levelApproval, String comment) {
        approvalHistoryLogRecorder.recordHistoryAndLog(
                approvalId, currentApprover.getId(), nodeMeasureId,
                ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalLogTypeCode.APPROVED.getCode(),
                levelApproval.getToMeasureLevelCode(), ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.LEVEL_UP_APPROVED.getCode(), comment);
    }

    /**
     * IL1: 단일 승인자(PMO) — 승인 즉시 전체 승인 완료 및 Measure 레벨 반영.
     */
    private void processApproveLevelUpIl1(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                          NodeMeasure measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        approvalMyApprovalsSystemLogRecorder.recordApproveLevelUp(measure, levelApproval);
        completeApprovalAndRequestLevelUp(approval.getId(), measure, levelApproval.getToMeasureLevelCode());
    }

    /**
     * IL2: Controller → Module Leader → PMO 순차 승인.
     * <ul>
     *   <li>다음 순서 승인자가 있으면: 현재 행 APPROVED, 다음 행 REQUEST로 추가, Measure 수정 시각만 갱신(레벨은 아직 미반영)</li>
     *   <li>마지막(PMO) 승인이면: {@link #completeApprovalAndRequestLevelUp}으로 승인 완료 + 레벨 반영</li>
     * </ul>
     */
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
            // 중간 단계: 다음 승인자에게 넘김
            measureApprovalCommandPort.saveApproverForRequest(approvalId, nextApproverId.get(), order + 1);
            recordApprovalHistoryAndLog(approvalId, currentApprover, nodeMeasureId, levelApproval, comment);
            approvalMyApprovalsSystemLogRecorder.recordApproveLevelUp(measure, levelApproval);
            nodeMeasureUpdateTimePort.updateTime(nodeMeasureId);
        } else {
            // 최종 단계: 승인 건 완료 + 실제 레벨 상승
            recordApprovalHistoryAndLog(approvalId, currentApprover, nodeMeasureId, levelApproval, comment);
            approvalMyApprovalsSystemLogRecorder.recordApproveLevelUp(measure, levelApproval);
            completeApprovalAndRequestLevelUp(approvalId, measure, levelApproval.getToMeasureLevelCode());
        }
    }

    /**
     * IL3: Controller → Module Leader 순차 승인.
     * <ul>
     *   <li>다음 순서 승인자가 있으면: 현재 행 APPROVED, 다음 행 REQUEST로 추가, Measure 수정 시각만 갱신(레벨은 아직 미반영)</li>
     *   <li>마지막(Module Leader) 승인이면: {@link #completeApprovalAndRequestLevelUp}으로 승인 완료 + 레벨 반영</li>
     * </ul>
     */
    private void processApproveLevelUpIl3(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                         NodeMeasure measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long approvalId = approval.getId();
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        LevelApprovalProcess process = LevelApprovalProcess.IL3;
        Integer order = currentApprover.getApprovalOrder();
        if (order == null) {
            log.error("승인 불가: approval_order 없음 approvalId={} approverId={}", approvalId, currentApprover.getId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
        }
        Optional<Long> nextApproverId = process.getNextApproverId(measure, order);
        if (nextApproverId.isPresent()) {
            measureApprovalCommandPort.saveApproverForRequest(approvalId, nextApproverId.get(), order + 1);
            recordApprovalHistoryAndLog(approvalId, currentApprover, nodeMeasureId, levelApproval, comment);
            approvalMyApprovalsSystemLogRecorder.recordApproveLevelUp(measure, levelApproval);
            nodeMeasureUpdateTimePort.updateTime(nodeMeasureId);
        } else {
            recordApprovalHistoryAndLog(approvalId, currentApprover, nodeMeasureId, levelApproval, comment);
            approvalMyApprovalsSystemLogRecorder.recordApproveLevelUp(measure, levelApproval);
            completeApprovalAndRequestLevelUp(approvalId, measure, levelApproval.getToMeasureLevelCode());
        }
    }

    /**
     * IL4: Controller 단일 승인 — 즉시 승인 완료 및 레벨 반영.
     */
    private void processApproveLevelUpIl4(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                         NodeMeasure measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        approvalMyApprovalsSystemLogRecorder.recordApproveLevelUp(measure, levelApproval);
        completeApprovalAndRequestLevelUp(approval.getId(), measure, levelApproval.getToMeasureLevelCode());
    }

    /**
     * 승인 건 마감 → Measure 레벨 반영 → Owner 승인완료 알림 적재 → 2.2 승인 완료 메일.
     * <p>IL2 중간 승인 단계에서는 호출하지 않음(최종 승인 시에만).</p>
     */
    private void completeApprovalAndRequestLevelUp(Long approvalId, NodeMeasure measure, String toMeasureLevelCode) {
        measureApprovalCommandPort.updateApprovalAsApproved(approvalId);
        measureLevelUpRequestUseCase.requestLevelUp(measure.getId(), toMeasureLevelCode);

        MeasureLevelCode levelCode = MeasureLevelCode.fromCode(toMeasureLevelCode);
        Long ownerId = measure.getMeasureOwnerId();
        if (ownerId != null) {
            approvalCompleteAlarmNotifyUseCase.notify(ApprovalCompleteAlarmNotifyCommand.builder()
                    .nodeBusinessId(measure.getNodeBusinessId())
                    .nodeMeasureId(measure.getId())
                    .measureTrackingId(measure.getTrackingId())
                    .measureName(measure.getName())
                    .measureLevelCode(levelCode)
                    .receiverMeasureOwnerId(String.valueOf(ownerId))
                    .build());
        } else {
            log.warn("레벨상향 승인 완료 알림 생략: Measure Owner 없음 measureId={}", measure.getId());
        }

        approvalRequestMailSender.sendLevelUpApprovalComplete(measure, toMeasureLevelCode);
    }
}
