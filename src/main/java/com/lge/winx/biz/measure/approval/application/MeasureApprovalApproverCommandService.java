package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.ApproverCommandRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalApproverCommandUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelCodeQueryPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureLevelUpPort;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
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
 * 승인자 승인/반려 처리 Service (ApproverCommand).
 * — drop / 권한이관 / level-up 별 처리.
 * — level-up: API는 레벨 무관하게 동일 수신, 내부에서 toLevelCode(01~04)에 따라 IL1~IL4 전용 메서드로 분기. 공통 검증·승인자 처리 후 레벨별 메서드에서 history/log 및 최종 승인(레벨 상승·IMPLEMENTATION 데이터 입력 등) 처리.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureApprovalApproverCommandService implements MeasureApprovalApproverCommandUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final MeasureLevelCodeQueryPort measureLevelCodeQueryPort;
    private final UserBusinessQueryPort userBusinessQueryPort;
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

        // 1) 데이터 변경 전 전체 validation 먼저 수행
        for (Long approvalId : request.getApprovalIdList()) {
            validateForApproveLevelUp(approvalId, userId, actualApproverIdLong);
        }
        // 2) 모두 통과 시 처리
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

    /**
     * 레벨 상향 승인 가능 여부만 검증 (데이터 변경 없음).
     * approval 조회·상태 검증, measure 조회·레벨 일치, 현재 승인자 권한 검증까지 수행.
     */
    private void validateForApproveLevelUp(Long approvalId, String userId, Long actualApproverIdLong) {
        ApprovalAndLevel approvalAndLevel = validateApprovalAndGetLevelApproval(approvalId, userId);
        NodeMeasureDto measure = getMeasureAndValidateLevel(approvalAndLevel.approval(), approvalAndLevel.levelApproval(), userId);
        getCurrentApproverAndValidatePermission(approvalId, measure, userId, actualApproverIdLong);
    }

    /**
     * 레벨 상향(Level-Up) 승인 처리 진입점.
     * <p>
     * 클라이언트는 대상 레벨(01~04) 구분 없이 동일 API로 호출하며, 본 메서드에서
     * 공통 검증 후 {@code measure_level_approval.to_measure_level_code}에 따라
     * IL1~IL4 전용 메서드로 분기한다.
     * </p>
     * <h3>처리 순서</h3>
     * <ol>
     *   <li>{@link #validateApprovalAndGetLevelApproval}: approval 조회 및 상태=REQUEST 검증, measure_level_approval 조회</li>
     *   <li>{@link #getMeasureAndValidateLevel}: measure 조회 및 활성 여부·현재 레벨(from) 일치 검증</li>
     *   <li>{@link #getCurrentApproverAndValidatePermission}: 현재 차례 승인자 조회 및 권한 검증(PMO 대리 승인 또는 해당 measure 승인자)</li>
     *   <li>{@code toLevelCode}(01~04)로 {@link LevelApprovalProcess} 결정 후 해당 IL1/IL2/IL3/IL4 메서드 호출</li>
     * </ol>
     * <h3>레벨별 분기</h3>
     * <ul>
     *   <li>IL1 (00→01 PLAN): 단일 PMO, 최종 승인만</li>
     *   <li>IL2 (01→02 IMPLEMENTATION): 순차 Controller → Module Leader → PMO, 다음 승인자 등록 또는 최종 승인</li>
     *   <li>IL3 (02→03 REALIZATION): 단일 Controller, 최종 승인만</li>
     *   <li>IL4 (03→04 REALIZATION_APPROVED): 단일 Controller, 최종 승인만</li>
     * </ul>
     *
     * @param approvalId           승인 요청 ID (measure_approval.id)
     * @param userId               요청자 사용자 ID (로그/에러용)
     * @param actualApproverIdLong 실제 승인 수행자 회원번호(member_no, Long). 승인자 기록 및 PMO 권한 검증에 사용
     * @param comment              승인 코멘트 (선택)
     */
    private void processApproveLevelUp(Long approvalId, String userId, Long actualApproverIdLong, String comment) {
        // 1) approval·level_approval 조회 및 REQUEST 상태 검증
        ApprovalAndLevel approvalAndLevel = validateApprovalAndGetLevelApproval(approvalId, userId);
        MeasureApproval approval = approvalAndLevel.approval();
        MeasureLevelApproval levelApproval = approvalAndLevel.levelApproval();
        // 2) measure 조회 및 활성/레벨 일치 검증
        NodeMeasureDto measure = getMeasureAndValidateLevel(approval, levelApproval, userId);
        // 3) 현재 차례 승인자 조회 및 권한 검증 (PMO 또는 해당 measure 승인자)
        MeasureApprover currentApprover = getCurrentApproverAndValidatePermission(approvalId, measure, userId, actualApproverIdLong);
        // 4) toLevelCode(01~04)에 따라 레벨별 처리 분기
        String toLevelCode = levelApproval.getToMeasureLevelCode();
        LevelApprovalProcess process = LevelApprovalProcess.fromLevelCode(toLevelCode);
        if (process == null) {
            log.error("승인 불가: 알 수 없는 toLevelCode approvalId={} toLevelCode={}", approvalId, toLevelCode);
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

    /** 공통: approval 조회 및 REQUEST 검증, measure_level_approval 조회. */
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

    /** 공통: measure 조회 및 is_active·레벨 일치 검증. */
    private NodeMeasureDto getMeasureAndValidateLevel(MeasureApproval approval, MeasureLevelApproval levelApproval, String userId) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        if (nodeMeasureId == null) {
            log.error("승인 불가: nodeMeasureId 없음 userId={} approvalId={}", userId, approval.getId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_INACTIVE_OR_LEVEL_MISMATCH);
        }
        // measure entity  조회 adapter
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

    /** 공통: 현재 차례 승인자 조회 및 권한 검증 (PMO 대리 승인 또는 해당 measure 승인자). */
    private MeasureApprover getCurrentApproverAndValidatePermission(Long approvalId, NodeMeasureDto measure, String userId, Long actualApproverIdLong) {
        MeasureApprover currentApprover = levelUpQueryPort.findCurrentRequestApproverByMeasureApprovalId(approvalId)
                .orElseThrow(() -> {
                    log.error("승인 불가: REQUEST 상태 승인자 없음 userId={} approvalId={}", userId, approvalId);
                    return new CustomApiException(BaseErrorCode.APPROVAL_NOT_IN_REQUEST_STATUS);
                });
        boolean isPmo = actualApproverIdLong != null
                && userBusinessQueryPort.findRoleCode(actualApproverIdLong, measure.getNodeBusinessId())
                        .filter(roleCode -> Role.PMO.getCode().equals(roleCode))
                        .isPresent();
        boolean isCurrentApprover = actualApproverIdLong != null && actualApproverIdLong.equals(currentApprover.getApproverId());
        if (!isPmo && !isCurrentApprover) {
            log.error("승인 불가: 권한 없음 userId={} approvalId={} currentApproverId={}", userId, approvalId, currentApprover.getApproverId());
            throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_APPROVER);
        }
        return currentApprover;
    }

    /** 공통: 승인 이력·로그 기록. */
    private void recordApprovalHistoryAndLog(Long approvalId, MeasureApprover currentApprover, Long nodeMeasureId,
                                            MeasureLevelApproval levelApproval, String comment) {
        approvalHistoryLogService.recordHistoryAndLog(
                approvalId, currentApprover.getId(), nodeMeasureId,
                ComApprovalTypeCode.LEVEL_UP.getCode(), ComApprovalLogTypeCode.APPROVED.getCode(),
                levelApproval.getToMeasureLevelCode(), ComMeasureLogTargetCode.APPROVAL.getCode(),
                MeasureLogTypeCode.LEVEL_UP_APPROVED.getCode(), comment);
    }

    /** IL1(00→01 PLAN): 단일 PMO. 최종 승인만 존재. */
    private void processApproveLevelUpIl1(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                          NodeMeasureDto measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        // TODO :  형두 선임님쪽 호출 예정 - Implementation DATA INPUT 호출
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        completeApprovalAndRequestLevelUp(approval.getId(), nodeMeasureId, levelApproval.getToMeasureLevelCode());
    }

    /** IL2(01→02 IMPLEMENTATION): 순차 Controller→Module Leader→PMO. 다음 승인자 있으면 등록+history/log/updateTime, 없으면 최종 승인(레벨 상승 →02 + IMPLEMENTATION 데이터 입력 요청). */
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

    /** IL3(02→03 REALIZATION): 단일 Controller. 최종 승인만 존재. */
    private void processApproveLevelUpIl3(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                          NodeMeasureDto measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        completeApprovalAndRequestLevelUp(approval.getId(), nodeMeasureId, levelApproval.getToMeasureLevelCode());
    }

    /** IL4(03→04 REALIZATION_APPROVED): 단일 Controller. 최종 승인만 존재. */
    private void processApproveLevelUpIl4(MeasureApproval approval, MeasureLevelApproval levelApproval,
                                          NodeMeasureDto measure, MeasureApprover currentApprover, Long actualApproverIdLong, String comment) {
        Long nodeMeasureId = approval.getNodeMeasureId();
        measureApprovalCommandPort.updateApproverAsApproved(currentApprover.getId(), actualApproverIdLong);
        recordApprovalHistoryAndLog(approval.getId(), currentApprover, nodeMeasureId, levelApproval, comment);
        completeApprovalAndRequestLevelUp(approval.getId(), nodeMeasureId, levelApproval.getToMeasureLevelCode());
    }

    /**
     * 공통: 레벨 상향 최종 승인 처리.
     * measure_approval 완료 처리 후 node_measure 레벨 상승만 요청한다.
     * 레벨별 추가 처리(예: IL2의 IMPLEMENTATION 데이터 입력 요청)는 각 processApproveLevelUpIlX에서 수행.
     *
     * @param approvalId         measure_approval.id
     * @param nodeMeasureId      node_measure.id
     * @param toMeasureLevelCode 상향 대상 레벨 코드 (01~04)
     */
    private void completeApprovalAndRequestLevelUp(Long approvalId, Long nodeMeasureId, String toMeasureLevelCode) {
        measureApprovalCommandPort.updateApprovalAsApproved(approvalId);
        measureLevelUpPort.requestLevelUp(nodeMeasureId, toMeasureLevelCode);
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
