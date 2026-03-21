package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.dto.NodeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.InitiativeContextQueryUseCase;
import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.biznodes.persistence.port.NodeContextQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryRequest;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL0UseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.syslog.application.enums.process.ProcessTemporarySaveDetailCode;
import com.lge.winx.biz.syslog.application.port.ProcessTemporarySaveSystemLogUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import org.springframework.util.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IL0 Measure 임시저장 UseCase 구현.
 * <p>레벨별 분기: IL0/IL1 = period 요청값 반영, IL2 이상 = startYear 고정 + endYear 확장만 허용(축소 불가) + PMO/Admin만.
 * 메저 히스토리(node_measure_history)는 initiative 변경 시 적재. measure_log는 적재하지 않음.</p>
 */
@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureTemporarySaveIL0Service implements NodeMeasureTemporarySaveIL0UseCase {

    /** period 반영 정책: 요청 그대로 vs IL2 확장만(endYear 확장만 허용) */
    private enum PeriodPolicy {
        /** IL0, IL1: 요청의 startYear/endYear 그대로 반영 */
        FROM_REQUEST,
        /** IL2 이상: startYear는 measure 기존값, endYear는 확장만 허용(축소 시 예외) */
        IL2_EXTEND_ONLY
    }

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureHistoryCommandPort nodeMeasureHistoryCommandPort;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final InitiativeContextQueryUseCase initiativeContextQueryUseCase;
    private final NodeContextQueryPort nodeContextQueryPort;
    private final ProcessTemporarySaveSystemLogUseCase processTemporarySaveSystemLogUseCase;
    private final UserBusinessQueryPort userBusinessQueryPort;

    @Override
    public Long saveTemporary(SaveNodeMeasureTemporaryRequest request) {
        // 요청자 식별자(수정자 ID)
        String updId = ContextInfoUtil.getContextMemberNoToString();
        // measure 존재 여부 조회, 없으면 예외
        NodeMeasure measure = getMeasureOrThrow(request.getMeasureId());
        // 레벨별 접근 권한 검증(IL0=owner/PMO/Admin, IL1+=PMO/Admin만)
        validateTemporarySavePermissionByLevel(measure);

        // 레벨에 따라 분기: IL0 / IL1 / IL2 이상
        if (MeasureLevelCode.IL0.getCode().equals(measure.getMeasureLevelCode())) {
            return executeForIL0(request, measure, updId);
        }
        if (MeasureLevelCode.IL1.getCode().equals(measure.getMeasureLevelCode())) {
            return executeForIL1(request, measure, updId);
        }
        return executeForIL2OrAbove(request, measure, updId);
    }

    /** IL0 전용: 필수값 검증 없음, period 요청값 반영. 공통 저장 후 SysLog 미저장. */
    private Long executeForIL0(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure, String updId) {
        Long initiativeId = resolveInitiativeId(request, measure);
        applyTemporarySave(request, measure, initiativeId, PeriodPolicy.FROM_REQUEST, updId);
        return request.getMeasureId();
    }

    /** IL1 전용: 전체 필수값 검증, period 요청값 그대로 반영. 공통 저장 후 SysLog 미저장. */
    private Long executeForIL1(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure, String updId) {
        validateAllDataRequiredForIL0Request(request);
        Long initiativeId = resolveInitiativeId(request, measure);
        applyTemporarySave(request, measure, initiativeId, PeriodPolicy.FROM_REQUEST, updId);
        return request.getMeasureId();
    }

    /** IL2 이상 전용: 전체 필수값 검증, startYear 고정 + endYear 확장만 허용. 공통 저장 후 Process(02) 임시저장 SysLog 저장. */
    private Long executeForIL2OrAbove(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure, String updId) {
        validateAllDataRequiredForIL0Request(request);
        validateEndYearNotReduced(request, measure);
        Long initiativeId = resolveInitiativeId(request, measure);
        applyTemporarySave(request, measure, initiativeId, PeriodPolicy.IL2_EXTEND_ONLY, updId);
        saveTemporarySaveSysLogIfNeeded(measure.getMeasureLevelCode(), measure.getNodeBusinessId(), request.getMeasureId());
        return request.getMeasureId();
    }

    /**
     * 공통 임시저장 처리: 이름 중복 검사 → command 생성 → update → initiative 변경 시 히스토리 적재.
     * period는 PeriodPolicy에 따라 반영(FROM_REQUEST=요청 그대로, IL2_EXTEND_ONLY=startYear 고정+endYear 확장만).
     */
    private void applyTemporarySave(
            SaveNodeMeasureTemporaryRequest request,
            NodeMeasure measure,
            Long initiativeId,
            PeriodPolicy periodPolicy,
            String updId) {
        validateNameNotDuplicate(request, measure, initiativeId);
        NodeMeasureTemporarySaveCommand command = buildTemporarySaveCommand(request, initiativeId, measure, periodPolicy);
        // IL0 스키마 기준 임시저장 update
        nodeMeasureCommandPort.updateTemporaryForIL0(request.getMeasureId(), command, updId);
        // initiative 변경 시 node_measure_history에 MOVE_NODE 이력 적재(measure_log 미적재)
        saveInitiativeChangeHistoryIfNeeded(measure, initiativeId, request.getMeasureId(), updId);
    }

    /** measure 조회. 없으면 INVALID_REQUEST */
    private NodeMeasure getMeasureOrThrow(Long measureId) {
        return nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
    }

    /**
     * 임시저장 접근 권한 검증.
     * IL0 = measureOwner 또는 해당 사업 PMO/Admin. IL0 이상 = PMO/Admin만.
     */
    private void validateTemporarySavePermissionByLevel(NodeMeasure measure) {
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        boolean isIL0 = MeasureLevelCode.IL0.getCode().equals(measure.getMeasureLevelCode());
        // IL0이고 현재 사용자가 measure owner면 통과
        if (isIL0 && currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        // 해당 사업의 PMO 또는 Admin이면 통과
        if (currentUserId != null && measure.getNodeBusinessId() != null) {
            boolean isPmoOrAdmin = userBusinessQueryPort.findRoleCode(currentUserId, measure.getNodeBusinessId())
                    .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                    .isPresent();
            if (isPmoOrAdmin) {
                return;
            }
        }
        throw new CustomApiException(BaseErrorCode.NODE_UPDATE_UNAUTHORIZED);
    }

    /** IL2 이상: endYear 축소 불가. 요청 endYear가 measure 기존 endYear보다 작으면 INVALID_REQUEST */
    private void validateEndYearNotReduced(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure) {
        Integer requestEndYear = request.getEndYear();
        Integer measureEndYear = measure.getEndYear();
        if (requestEndYear != null && measureEndYear != null && requestEndYear < measureEndYear) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    /** IL1 이상일 때만: 요청 필드 전체 필수. 하나라도 비어 있으면 INVALID_REQUEST */
    private void validateAllDataRequiredForIL0Request(SaveNodeMeasureTemporaryRequest request) {
        // initiative, LE, CC, owner, startYear, endYear, name, measureType 하나라도 없으면 INVALID_REQUEST
        if (request.getInitiativeId() == null
                || !StringUtils.hasText(request.getLegalEntityCode())
                || !StringUtils.hasText(request.getCostCenterCode())
                || request.getMeasureOwnerId() == null
                || request.getStartYear() == null
                || request.getEndYear() == null
                || !StringUtils.hasText(request.getName())
                || !StringUtils.hasText(request.getMeasureTypeCode())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    /**
     * initiative ID 결정.
     * 요청이 null이면 measure 기존값 사용. 값이 있으면 동일 사업 소속인지 검증 후 반환.
     */
    private Long resolveInitiativeId(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure) {
        Long initiativeId = request.getInitiativeId();
        // 요청에 initiative 없으면 measure 기존 initiative 사용
        if (initiativeId == null) {
            return measure.getNodeInitiativeId();
        }
        // initiative 존재 여부 및 동일 사업 소속 검증
        InitiativeContextDto context = initiativeContextQueryPort.findContextByInitiativeId(initiativeId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
        if (!Objects.equals(context.getBusinessId(), measure.getNodeBusinessId())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        return initiativeId;
    }

    /** 이름 변경 시 동일 initiative 하위에서 measure name 중복 여부 검사. 중복이면 MEASURE_EXIST */
    private void validateNameNotDuplicate(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure, Long initiativeId) {
        // 이름이 그대로면 중복 검사 불필요
        if (Objects.equals(request.getName(), measure.getName())) {
            return;
        }
        // 동일 initiative 하위에 동일 name 존재 시 MEASURE_EXIST
        if (nodeMeasureQueryPort.existsByNodeInitiativeIdAndName(initiativeId, request.getName())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
        }
    }

    /**
     * IL0 임시저장용 command 생성.
     * staffing은 initiative 동일 시 measure 기준, 변경 시 initiative context 기준.
     * FROM_REQUEST: 요청의 startYear/endYear 그대로. IL2_EXTEND_ONLY: startYear는 measure 기존값, endYear는 요청값(확장만 허용, 검증은 호출 전 수행).
     */
    private NodeMeasureTemporarySaveCommand buildTemporarySaveCommand(
            SaveNodeMeasureTemporaryRequest request,
            Long initiativeId,
            NodeMeasure measure,
            PeriodPolicy periodPolicy) {
        NodeMeasureTemporarySaveCommand command = NodeMeasureTemporarySaveCommand.of(request, initiativeId);
        if (command.getCurrencyCode() == null && measure.getCurrencyCode() != null) {
            command.setCurrencyCode(measure.getCurrencyCode());
        }
        if (command.getDepartmentCode() == null) {
            command.setDepartmentCode(measure.getDepartmentCode());
        }
        if (periodPolicy == PeriodPolicy.IL2_EXTEND_ONLY) {
            command.setStartYear(measure.getStartYear());
            command.setEndYear(request.getEndYear());
        }
        // initiative 동일 시: staffing은 measure 기준
        if (Objects.equals(initiativeId, measure.getNodeInitiativeId())) {
            command.setPmoId(measure.getPmoId());
            command.setModuleLeaderId(measure.getModuleLeaderId());
            command.setModuleControllerId(measure.getModuleControllerId());
            command.setBoardCoachId(measure.getBoardCoachId());
            if (command.getMeasureOwnerId() == null) {
                command.setMeasureOwnerId(measure.getMeasureOwnerId());
            }
        } else {
            // initiative 변경 시: 권한 상속 — 기존 measure에 해당 담당자가 없을 때만 initiative context 값으로 set
            NodeContextDto initiativeContext = nodeContextQueryPort.findInitiativeContext(initiativeId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
            command.setPmoId(measure.getPmoId() != null ? measure.getPmoId() : initiativeContext.getPmoId());
            command.setModuleLeaderId(measure.getModuleLeaderId() != null ? measure.getModuleLeaderId() : initiativeContext.getModuleLeaderId());
            command.setModuleControllerId(measure.getModuleControllerId() != null ? measure.getModuleControllerId() : initiativeContext.getModuleControllerId());
            command.setBoardCoachId(measure.getBoardCoachId() != null ? measure.getBoardCoachId() : initiativeContext.getBoardCoachId());
            if (command.getMeasureOwnerId() == null) {
                command.setMeasureOwnerId(measure.getMeasureOwnerId());
            }
        }
        return command;
    }

    /**
     * initiative가 변경된 경우에만 node_measure_history에 MOVE_NODE 이력 적재.
     * from/to module id 설정 후 saveChangeRecord 호출. (measure_log는 적재하지 않음)
     */
    private void saveInitiativeChangeHistoryIfNeeded(NodeMeasure measure, Long newInitiativeId, Long measureId, String updId) {
        // initiative 변경 없으면 이력 미적재
        if (Objects.equals(newInitiativeId, measure.getNodeInitiativeId())) {
            return;
        }
        InitiativeContextDto oldContext = initiativeContextQueryUseCase.getContext(measure.getNodeInitiativeId());
        InitiativeContextDto newContext = initiativeContextQueryUseCase.getContext(newInitiativeId);
        Long fromNodeModuleId = oldContext.getModuleId();
        Long toNodeModuleId = newContext.getModuleId();

        // update 반영된 measure로 히스토리 command 생성
        NodeMeasure updatedMeasure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
        NodeMeasureHistoryChangeCommand historyCommand = NodeMeasureHistoryChangeCommandMapper.from(
                updatedMeasure, fromNodeModuleId, toNodeModuleId);
        historyCommand.setMeasureChangeTypeCode(ComMeasureChangeTypeCode.MOVE_NODE.getCode());
        historyCommand.setIsChangedNodeModuleId(!Objects.equals(fromNodeModuleId, toNodeModuleId));
        historyCommand.setIsChangedNodeInitiativeId(true);
        nodeMeasureHistoryCommandPort.saveChangeRecord(historyCommand, updId);
    }

    /** IL2 이상이고 businessId가 있을 때만 Process(02) 임시저장 SysLog 저장. detail = IDENTIFICATION */
    private void saveTemporarySaveSysLogIfNeeded(String measureLevelCode, Long businessId, Long measureId) {
        // IL0/IL1이거나 businessId 없으면 SysLog 미저장
        boolean isIL2OrAbove = !MeasureLevelCode.IL0.getCode().equals(measureLevelCode)
                && !MeasureLevelCode.IL1.getCode().equals(measureLevelCode);
        if (!isIL2OrAbove || businessId == null) {
            return;
        }
        processTemporarySaveSystemLogUseCase.save(
                ProcessTemporarySaveDetailCode.IDENTIFICATION,
                businessId,
                measureId);
    }
}
