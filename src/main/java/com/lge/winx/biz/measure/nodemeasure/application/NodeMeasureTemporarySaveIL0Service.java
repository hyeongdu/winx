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
import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL0UseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.syslog.application.enums.process.ProcessTemporarySaveDetailCode;
import com.lge.winx.biz.syslog.application.port.ProcessTemporarySaveSystemLogUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureHistoryCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.task.application.port.MeasureTaskPlanCommandPort;
import com.lge.winx.biz.measure.task.application.dto.TaskPlanSaveCommand;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.potential.persistence.port.MeasurePotentialPlanCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.common.enums.ComMeasureChangeTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IL0 Measure 임시저장 UseCase 구현.
 * <p>레벨별 분기: IL0/IL1 = period 요청값 반영, IL2 이상 = startYear 고정 + endYear 확장만 허용(축소 불가) + PMO/Admin만.
 * 메저 히스토리(node_measure_history)는 initiative 변경 시 적재. measure_log는 적재하지 않음.</p>
 */
@Slf4j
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
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final NodeMeasurePeriodValidationComponent nodeMeasurePeriodValidationComponent;
    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasureTaskPlanCommandPort measureTaskPlanCommandPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialPlanCommandPort measurePotentialPlanCommandPort;

    @Override
    public Long saveTemporary(SaveNodeMeasureTemporaryRequest request) {
        // 요청자 식별자(수정자 ID)
        String updId = ContextInfoUtil.getContextMemberNoToString();
        log.info(
                "IL0 temp save start: measureId={}, updId={}, reqInitiativeId={}, reqDept={}, reqLe={}, reqCc={}, reqOwnerId={}, reqYears={}-{}, reqMeasureTypeCode={}, currencyRawPresent={}",
                request.getMeasureId(),
                updId,
                request.getInitiativeId(),
                request.getDepartmentCode(),
                request.getLegalEntityCode(),
                request.getCostCenterCode(),
                request.getMeasureOwnerId(),
                request.getStartYear(),
                request.getEndYear(),
                request.getMeasureTypeCode(),
                StringUtils.hasText(request.getCurrency()));

        // measure 존재 여부 조회, 없으면 예외
        NodeMeasure measure = getMeasureOrThrow(request.getMeasureId());
        log.info(
                "IL0 temp save: loaded measure id={}, level={}, nodeBusinessId={}, dbInitiativeId={}, dbCc={}, dbMeasureTypeCode={}, dbCurrency={}, dbYears={}-{}",
                measure.getId(),
                measure.getMeasureLevelCode(),
                measure.getNodeBusinessId(),
                measure.getNodeInitiativeId(),
                measure.getMeasureCostCenterCode(),
                measure.getMeasureTypeCode(),
                measure.getCurrencyCode(),
                measure.getStartYear(),
                measure.getEndYear());
        // 레벨별 접근 권한 검증(IL0=owner/PMO/Admin, IL1+=PMO/Admin만)
        validateTemporarySavePermissionByLevel(measure);

        MeasureLevelCode level = MeasureLevelCode.fromCode(measure.getMeasureLevelCode());

        // 레벨에 따라 분기: IL0 / IL1 / IL2 이상
        Long result = switch (level) {
            case IL0 -> executeForIL0(request, measure, updId);
            case IL1 -> executeForIL1(request, measure, updId);
            default -> executeForIL2OrAbove(request, measure, updId);
        };
        log.info("NodeMeasure IL0 API temporary save done. measureId={}, returnedMeasureId={}, branch={}, updId={}",
                request.getMeasureId(), result, level, updId);
        return result;
    }

    /** IL0 전용: 필수값 검증 없음(departmentCode 포함). period 요청값 반영. 공통 저장 후 SysLog 미저장. */
    private Long executeForIL0(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure, String updId) {
        Long initiativeId = resolveInitiativeId(request, measure);
        applyTemporarySave(request, measure, initiativeId, PeriodPolicy.FROM_REQUEST, updId);
        return request.getMeasureId();
    }

    /** IL1 전용: 전체 필수값 검증, period 요청값 그대로 반영. 공통 저장 후 SysLog 미저장. */
    private Long executeForIL1(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure, String updId) {
        validateAllDataRequiredForIL0Request(request, measure);
        nodeMeasurePeriodValidationComponent.validateStartYearNotChangedForNonIL0(request, measure);
        Long initiativeId = resolveInitiativeId(request, measure);
        applyTemporarySave(request, measure, initiativeId, PeriodPolicy.FROM_REQUEST, updId);
        applyIL1EndYearReductionSideEffectsIfNeeded(request, measure, updId);
        return request.getMeasureId();
    }

    /** IL2 이상 전용: 전체 필수값 검증, startYear 고정 + endYear 확장만 허용. 공통 저장 후 Process(02) 임시저장 SysLog 저장. */
    private Long executeForIL2OrAbove(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure, String updId) {
        validateAllDataRequiredForIL0Request(request, measure);
        nodeMeasurePeriodValidationComponent.validateStartYearNotChangedForNonIL0(request, measure);
        nodeMeasurePeriodValidationComponent.validateEndYearNotReducedForIL2OrAbove(request, measure);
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
        log.info(
                "applyTemporarySave: measureId={}, initiativeId={}, periodPolicy={}, nameLength={}",
                request.getMeasureId(),
                initiativeId,
                periodPolicy,
                request.getName() != null ? request.getName().length() : null);
        validateNameNotDuplicate(request, measure, initiativeId);
        NodeMeasureTemporarySaveCommand command = buildTemporarySaveCommand(request, initiativeId, measure, periodPolicy);
        log.info(
                "applyTemporarySave: command ready measureId={}, le={}, cc={}, dept={}, ownerId={}, measureTypeCode={}, years={}-{}, currency={}",
                request.getMeasureId(),
                command.getLegalEntityCode(),
                command.getCostCenterCode(),
                command.getDepartmentCode(),
                command.getMeasureOwnerId(),
                command.getMeasureTypeCode(),
                command.getStartYear(),
                command.getEndYear(),
                command.getCurrencyCode());
        // IL0 스키마 기준 임시저장 update
        nodeMeasureCommandPort.updateTemporaryForIL0(request.getMeasureId(), command, updId);
        log.info("applyTemporarySave: updateTemporaryForIL0 done measureId={}", request.getMeasureId());
        // initiative 변경 시 node_measure_history에 MOVE_NODE 이력 적재(measure_log 미적재)
        saveInitiativeChangeHistoryIfNeeded(measure, initiativeId, request.getMeasureId(), updId);
    }

    /** measure 조회. 없으면 INVALID_REQUEST */
    private NodeMeasure getMeasureOrThrow(Long measureId) {
        return nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> {
                    log.warn("IL0 temp save: measure not found measureId={}", measureId);
                    return new CustomApiException(
                            BaseErrorCode.INVALID_REQUEST,
                            BaseErrorCode.INVALID_REQUEST.getValue() + " [measureId: 존재하지 않음]");
                });
    }

    /**
     * 임시저장 접근 권한 검증.
     * IL0 = measureOwner 또는 해당 사업 PMO/Admin. IL0 이상 = PMO/Admin만.
     */
    private void validateTemporarySavePermissionByLevel(NodeMeasure measure) {
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        boolean isIL0 = MeasureLevelCode.IL0.getCode().equals(measure.getMeasureLevelCode());
        log.debug(
                "validateTemporarySavePermissionByLevel start. isIL0={}, currentUserId={}, measureOwnerId={}, nodeBusinessId={}",
                isIL0, currentUserId, measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        // IL0이고 현재 사용자가 measure owner면 통과
        if (isIL0 && currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            log.debug("validateTemporarySavePermissionByLevel pass: measure owner.");
            return;
        }
        // 해당 사업의 PMO 또는 Admin이면 통과
        boolean isPmoOrAdmin = userBusinessRoleResolver.isPmoOrAdmin(currentUserId, measure.getNodeBusinessId());
        if (isPmoOrAdmin) {
            log.debug("validateTemporarySavePermissionByLevel pass: PMO/Admin role.");
            return;
        }
        log.warn(
                "validateTemporarySavePermissionByLevel unauthorized. isIL0={}, currentUserId={}, measureOwnerId={}, nodeBusinessId={}",
                isIL0, currentUserId, measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.NODE_UPDATE_UNAUTHORIZED);
    }

    /**
     * IL1·IL2+ 분기에서만 호출(IL0 measure는 호출하지 않음).
     * <p>{@code departmentCode}는 이 검증에서만 요청 필수. IL0 measure는 비필수이며 {@link #buildTemporarySaveCommand}에서
     * 미입력·공백 시 기존값 유지.</p>
     * <p>그 외 일부 필드는 command 생성 시 기존 measure로 보강 가능.</p>
     * <p>{@code costCenterCode}는 요청·DB 모두 비어 있어도 허용(null 유지). 둘 중 하나만 있으면 {@link #buildTemporarySaveCommand}에서 반영.</p>
     */
    private void validateAllDataRequiredForIL0Request(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure) {
        Long mid = request.getMeasureId();
        invalidRequestIf(!hasInitiativeForSave(request, measure), "initiativeId", mid);
        invalidRequestIf(!StringUtils.hasText(request.getDepartmentCode()), "departmentCode", mid);
        invalidRequestIf(
                !hasTextOrMeasureField(request.getLegalEntityCode(), measure.getMeasureLegalEntityCode()),
                "legalEntityCode",
                mid);
        if (!hasTextOrMeasureField(request.getCostCenterCode(), measure.getMeasureCostCenterCode())) {
            log.warn(
                    "IL0 temp save: costCenterCode missing on request and measure (will persist null if command stays empty) measureId={}",
                    mid);
        }
        invalidRequestIf(!hasOwnerForSave(request, measure), "measureOwnerId", mid);
        invalidRequestIf(!hasYearOrMeasure(request.getStartYear(), measure.getStartYear()), "startYear", mid);
        invalidRequestIf(!hasYearOrMeasure(request.getEndYear(), measure.getEndYear()), "endYear", mid);
        invalidRequestIf(!StringUtils.hasText(request.getName()), "name", mid);
        invalidRequestIf(
                !hasTextOrMeasureField(request.getMeasureTypeCode(), measure.getMeasureTypeCode()),
                "measureTypeCode",
                mid);
    }

    private void invalidRequestIf(boolean violation, String fieldHint, Long measureId) {
        if (violation) {
            log.warn("IL0 temp save IL1+ validation failed: fieldHint={}, measureId={}", fieldHint, measureId);
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    BaseErrorCode.INVALID_REQUEST.getValue() + " [" + fieldHint + "]");
        }
    }

    private static boolean hasTextOrMeasureField(String requestValue, String measureValue) {
        return StringUtils.hasText(requestValue) || StringUtils.hasText(measureValue);
    }

    private static boolean hasYearOrMeasure(Integer requestYear, Integer measureYear) {
        return requestYear != null || measureYear != null;
    }

    private static boolean hasInitiativeForSave(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure) {
        return request.getInitiativeId() != null || measure.getNodeInitiativeId() != null;
    }

    private static boolean hasOwnerForSave(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure) {
        return request.getMeasureOwnerId() != null || measure.getMeasureOwnerId() != null;
    }

    /**
     * 통화: 요청에 유효한 코드가 없으면 DB measure 값, measure 도 없거나 빈 값이면 KRW.
     */
    private void resolveCurrencyForTemporarySave(NodeMeasureTemporarySaveCommand command, NodeMeasure measure) {
        if (StringUtils.hasText(command.getCurrencyCode())) {
            log.info(
                    "IL0 temp save currency: source=REQUEST measureId={}, code={}",
                    measure.getId(),
                    command.getCurrencyCode());
            return;
        }
        if (StringUtils.hasText(measure.getCurrencyCode())) {
            command.setCurrencyCode(measure.getCurrencyCode().trim());
            log.info(
                    "IL0 temp save currency: source=DB_MEASURE measureId={}, code={}",
                    measure.getId(),
                    command.getCurrencyCode());
            return;
        }
        command.setCurrencyCode(CurrencyCode.KRW.getCode());
        log.info("IL0 temp save currency: source=DEFAULT_KRW measureId={}", measure.getId());
    }

    /**
     * initiative ID 결정.
     * 요청이 null이면 measure 기존값 사용. 값이 있으면 동일 사업 소속인지 검증 후 반환.
     */
    private Long resolveInitiativeId(SaveNodeMeasureTemporaryRequest request, NodeMeasure measure) {
        Long initiativeId = request.getInitiativeId();
        // 요청에 initiative 없으면 measure 기존 initiative 사용
        if (initiativeId == null) {
            log.info(
                    "resolveInitiativeId: request null, using measure.nodeInitiativeId={} measureId={}",
                    measure.getNodeInitiativeId(),
                    measure.getId());
            return measure.getNodeInitiativeId();
        }
        // initiative 존재 여부 및 동일 사업 소속 검증
        InitiativeContextDto context = initiativeContextQueryPort.findContextByInitiativeId(initiativeId)
                .orElseThrow(() -> {
                    log.warn(
                            "resolveInitiativeId: initiative not found initiativeId={}, measureId={}",
                            initiativeId,
                            measure.getId());
                    return new CustomApiException(
                            BaseErrorCode.INVALID_REQUEST,
                            BaseErrorCode.INVALID_REQUEST.getValue() + " [initiativeId: 존재하지 않음]");
                });
        if (!Objects.equals(context.getBusinessId(), measure.getNodeBusinessId())) {
            log.warn(
                    "resolveInitiativeId: business mismatch initiativeId={}, initiativeBusinessId={}, measureBusinessId={}, measureId={}",
                    initiativeId,
                    context.getBusinessId(),
                    measure.getNodeBusinessId(),
                    measure.getId());
            throw new CustomApiException(
                    BaseErrorCode.INVALID_REQUEST,
                    BaseErrorCode.INVALID_REQUEST.getValue() + " [initiativeId: 해당 measure 사업과 불일치]");
        }
        log.info("resolveInitiativeId: ok initiativeId={}, measureId={}", initiativeId, measure.getId());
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
            log.warn(
                    "validateNameNotDuplicate: duplicate name under initiative initiativeId={}, measureId={}",
                    initiativeId,
                    measure.getId());
            throw new CustomApiException(BaseErrorCode.MEASURE_EXIST);
        }
    }

    /**
     * IL0 임시저장용 command 생성.
     * staffing은 initiative 동일 시 measure 기준, 변경 시 initiative context 기준.
     * FROM_REQUEST: 요청 연도·코드 필드, 미입력 시 measure 기존값 유지.
     * IL2_EXTEND_ONLY: startYear는 measure 기존값, endYear는 요청값(미입력 시 measure 유지, 확장만 허용·검증은 호출 전 수행).
     */
    private NodeMeasureTemporarySaveCommand buildTemporarySaveCommand(
            SaveNodeMeasureTemporaryRequest request,
            Long initiativeId,
            NodeMeasure measure,
            PeriodPolicy periodPolicy) {
        NodeMeasureTemporarySaveCommand command = NodeMeasureTemporarySaveCommand.of(request, initiativeId);
        resolveCurrencyForTemporarySave(command, measure);
        // Measure IL0만: department 미입력·공백이면 기존값 유지. IL1+는 validateAllDataRequiredForIL0Request 에서 요청 필수.
        if (MeasureLevelCode.IL0.getCode().equals(measure.getMeasureLevelCode())
                && !StringUtils.hasText(command.getDepartmentCode())) {
            command.setDepartmentCode(measure.getDepartmentCode());
        }
        if (!StringUtils.hasText(command.getLegalEntityCode())) {
            command.setLegalEntityCode(measure.getMeasureLegalEntityCode());
        }
        if (!StringUtils.hasText(command.getCostCenterCode())) {
            command.setCostCenterCode(measure.getMeasureCostCenterCode());
        }
        log.info(
                "IL0 temp save merged fields: measureId={}, reqMeasureTypeCode={}, dbMeasureTypeCode={}, finalMeasureTypeCode={}, requestCurrencyRaw={}, resolvedCurrencyCode={}",
                measure.getId(),
                request.getMeasureTypeCode(),
                measure.getMeasureTypeCode(),
                command.getMeasureTypeCode(),
                request.getCurrency(),
                command.getCurrencyCode());
        if (periodPolicy == PeriodPolicy.IL2_EXTEND_ONLY) {
            command.setStartYear(measure.getStartYear());
            command.setEndYear(request.getEndYear() != null ? request.getEndYear() : measure.getEndYear());
        } else {
            if (command.getStartYear() == null) {
                command.setStartYear(measure.getStartYear());
            }
            if (command.getEndYear() == null) {
                command.setEndYear(measure.getEndYear());
            }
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

    /**
     * IL1에서 endYear 축소 시 후처리:
     * 1) task plan endDate 전체 null 처리
     * 2) potential plan detail 중 축소로 제외된 연도(year > requestEndYear) 삭제
     */
    private void applyIL1EndYearReductionSideEffectsIfNeeded(
            SaveNodeMeasureTemporaryRequest request,
            NodeMeasure measure,
            String updId) {
        Integer requestEndYear = request.getEndYear();
        Integer measureEndYear = measure.getEndYear();
        if (requestEndYear == null || measureEndYear == null || requestEndYear >= measureEndYear) {
            return;
        }
        clearTaskPlanEndDates(request.getMeasureId(), updId);
        deletePotentialPlanDetailsBeyondEndYear(request.getMeasureId(), requestEndYear);
    }

    /** 해당 measure의 task plan 종료일을 모두 null로 초기화 */
    private void clearTaskPlanEndDates(Long measureId, String updId) {
        List<MeasureTaskPlan> plans = measureTaskPlanQueryPort.findByNodeMeasureId(measureId);
        for (MeasureTaskPlan plan : plans) {
            if (plan.getEndDate() == null) {
                continue;
            }
            TaskPlanSaveCommand cmd = new TaskPlanSaveCommand();
            cmd.setTaskPlanId(plan.getId());
            cmd.setName(plan.getAction());
            cmd.setTaskStatusCode(plan.getTaskStatusCode());
            cmd.setStartDate(plan.getStartDate());
            cmd.setEndDate(null);
            cmd.setRemarks(plan.getRemarks());
            cmd.setTrackingId(plan.getTrackingId());
            measureTaskPlanCommandPort.updatePlan(plan.getId(), cmd, updId);
        }
    }

    /** 해당 measure의 potential plan detail 중 requestEndYear 초과 연도 데이터를 삭제 */
    private void deletePotentialPlanDetailsBeyondEndYear(Long measureId, Integer requestEndYear) {
        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findByNodeMeasureId(measureId);
        if (plans.isEmpty()) {
            return;
        }
        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();
        List<MeasurePotentialPlanDetail> details = measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(planIds);
        for (MeasurePotentialPlanDetail detail : details) {
            if (detail.getYear() != null && detail.getYear() > requestEndYear) {
                measurePotentialPlanCommandPort.deleteDetail(detail.getId());
            }
        }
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
