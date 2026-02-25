package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.NodeMeasureResponse;
import com.lge.winx.biz.measure.approval.application.dto.LevelUpApprovalRequestCommand;
import com.lge.winx.biz.measure.approval.application.dto.MeasureApprovalSaveCommand;
import com.lge.winx.biz.measure.approval.application.enums.LevelApprovalProcess;
import com.lge.winx.biz.measure.approval.application.port.LevelUpApprovalRequestUseCase;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalCommandPort;
import com.lge.winx.biz.measure.approval.persistence.port.MeasureApprovalLevelUpQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.biz.measure.measureLog.persistence.port.NodeMeasureUpdateTimePort;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureValidationUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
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
 * 레벨상향 승인 요청 UseCase 구현 (IL1~IL4).
 * Level-up 관련 로직은 모두 여기서 직접 구현. drop/transfer/level-up 공통으로 쓰는 Port·History·UpdateTime은 동일하게 주입받아 사용.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class LevelUpApprovalRequestCommandService implements LevelUpApprovalRequestUseCase {

    private final MeasureApprovalCommandPort measureApprovalCommandPort;
    private final MeasureApprovalLevelUpQueryPort levelUpQueryPort;
    private final NodeMeasureValidationUseCase measureValidationUseCase;
    private final UserBusinessQueryPort userBusinessQueryPort;
    private final MeasureApprovalHistoryLogCommandService approvalHistoryLogService;
    private final NodeMeasureUpdateTimePort measureUpdateTimePort;
    private final ProcessRequestSystemLogUseCase processRequestSystemLogUseCase;

    @Override
    public NodeMeasureResponse execute(LevelUpApprovalRequestCommand command) {
        Long measureId = command.getMeasureId();
        String comment = command.getComment();
        MeasureLevelCode fromLevel = toFromLevel(command.getFromMeasureLevelCode());

        String fromCode = fromLevel.getCode();
        String toCode;
        LevelApprovalProcess process;
        switch (fromLevel) {
            case IL0 -> {
                toCode = MeasureLevelCode.IL1.getCode();
                process = LevelApprovalProcess.IL1;
            }
            case IL1 -> {
                toCode = MeasureLevelCode.IL2.getCode();
                process = LevelApprovalProcess.IL2;
            }
            case IL2 -> {
                toCode = MeasureLevelCode.IL3.getCode();
                process = LevelApprovalProcess.IL3;
            }
            case IL3 -> {
                toCode = MeasureLevelCode.IL4.getCode();
                process = LevelApprovalProcess.IL4;
            }
            default -> throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        // Level-up 전용: 이중 요청 방지
        if (levelUpQueryPort.existsRequestApprovalByMeasureId(measureId)) {
            log.error("이중 요청 차단: measure에 진행 중인 승인 요청 존재 measureId={}", measureId);
            throw new CustomApiException(BaseErrorCode.APPROVAL_DUPLICATE_REQUEST);
        }
        NodeMeasure measure = measureValidationUseCase.validateCompleteness(measureId, fromCode);
        validateLevelUpApprovalRequestPermission(measure);

        String userId = ContextInfoUtil.getContextUser().id();
        Long measureApprovalId = createLevelUpApprovalRequest(userId, measureId, fromCode, toCode, comment);
        Long firstApproverId = process.getNextApproverId(measure, 0)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_APPROVER_REQUIRED));
        Long measureApproverId = measureApprovalCommandPort.saveApproverForRequest(measureApprovalId, firstApproverId, 1);
        approvalHistoryLogService.recordLevelUpRequestHistoryAndLog(
                measureApprovalId, measureApproverId, measureId, measure.getMeasureLevelCode(), comment);
        measureUpdateTimePort.updateTime(measureId);
        processRequestSystemLogUseCase.save(
                fromLevel,
                ApprovalRequestTypeCode.LEVEL_UP,
                measure.getNodeBusinessId(),
                measure.getId());

        return NodeMeasureResponse.builder().nodeMeasureId(measure.getId()).build();
    }

    private Long createLevelUpApprovalRequest(String requester, Long measureId, String fromMeasureLevelCode,
                                             String toMeasureLevelCode, String comment) {
        log.info("승인요청 로그: requesterId={} nodeMeasureId={}, fromMeasureLevelCode={}, toMeasureLevelCode={}",
                requester, measureId, fromMeasureLevelCode, toMeasureLevelCode);
        int requestCount = levelUpQueryPort.countLevelUpApprovalRequestsByNodeMeasureIdAndFromLevel(measureId, fromMeasureLevelCode);
        MeasureApprovalSaveCommand command = MeasureApprovalSaveCommand.builder()
                .nodeMeasureId(measureId)
                .approvalTypeCode(ComApprovalTypeCode.LEVEL_UP.getCode())
                .approvalStatusCode(ComApprovalStatusCode.REQUEST.getCode())
                .measureLevelCode(fromMeasureLevelCode)
                .requesterId(requester)
                .requestDate(AppClock.nowDateTime())
                .comment(comment)
                .requestCount(requestCount)
                .regId(requester)
                .build();
        Long measureApprovalId = measureApprovalCommandPort.create(command);
        measureApprovalCommandPort.createLevelApprovalDetail(measureApprovalId, fromMeasureLevelCode, toMeasureLevelCode);
        return measureApprovalId;
    }

    /** 외부에서 받은 레벨 코드(00~03)를 enum으로 변환. IL4(04)는 from으로 불가. */
    private static MeasureLevelCode toFromLevel(String fromMeasureLevelCode) {
        if (fromMeasureLevelCode == null || fromMeasureLevelCode.isBlank()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        try {
            MeasureLevelCode level = MeasureLevelCode.fromCode(fromMeasureLevelCode);
            if (level == MeasureLevelCode.IL4) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
            return level;
        } catch (IllegalArgumentException e) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    private void validateLevelUpApprovalRequestPermission(NodeMeasure measure) {
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (currentUserId != null && measure.getNodeBusinessId() != null) {
            boolean isPmoOrAdmin = userBusinessQueryPort.findRoleCode(currentUserId, measure.getNodeBusinessId())
                    .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                    .isPresent();
            if (isPmoOrAdmin) return;
        }
        log.warn("승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }
}
