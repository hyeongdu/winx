package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanDetailItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryIL1Request;
import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanChangeSnapshot;
import com.lge.winx.biz.measure.nodemeasure.application.dto.PotentialPlanUpdateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateChangeDto;
import com.lge.winx.biz.measure.nodemeasure.application.dto.TaskPlanDateSnapshot;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTemporarySaveChangeFlags;
import com.lge.winx.biz.measure.nodemeasure.application.dto.MeasureTemporarySaveHistoryLogCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureHistoryChangeCommand;
import com.lge.winx.biz.measure.nodemeasure.application.mapper.NodeMeasureHistoryChangeCommandMapper;
import com.lge.winx.biz.measure.nodemeasure.application.component.MeasureIntermediateAccountValidator;
import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTemporarySaveLookupActiveValidator;
import com.lge.winx.biz.measure.nodemeasure.application.component.PotentialPlanAccountCheckRow;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL1UseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialPlanUpdateUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.TaskPlanDateUpdateUseCase;
import com.lge.winx.biz.measure.measurelog.application.port.MeasureUnifiedLogUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanSaveCommand;
import com.lge.winx.biz.measure.potential.persistence.port.MeasurePotentialPlanCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.task.domain.TaskValidator;
import com.lge.winx.biz.measure.task.application.dto.TaskPlanSaveCommand;
import com.lge.winx.biz.measure.task.application.port.MeasureTaskPlanCommandPort;
import com.lge.winx.biz.syslog.application.enums.process.ProcessTemporarySaveDetailCode;
import com.lge.winx.biz.syslog.application.port.ProcessTemporarySaveSystemLogUseCase;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import org.springframework.util.StringUtils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * IL1 Measure 임시저장 UseCase 구현.
 * <p>IL0에서는 호출 불가(INVALID_REQUEST). IL2를 기점으로 분기: IL1 = 필수값 검증 없음, IL2 이상 = 모든 데이터 필수 + Process(02) 임시저장 SysLog(detail=DETAILING_PLAN) 적재.</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureTemporarySaveIL1Service implements NodeMeasureTemporarySaveIL1UseCase {

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasureTaskPlanCommandPort measureTaskPlanCommandPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialPlanCommandPort measurePotentialPlanCommandPort;
    private final ProcessTemporarySaveSystemLogUseCase processTemporarySaveSystemLogUseCase;
    private final UserBusinessRoleResolver userBusinessRoleResolver;
    private final TaskPlanDateUpdateUseCase taskPlanDateUpdateUseCase;
    private final PotentialPlanUpdateUseCase potentialPlanUpdateUseCase;
    private final MeasureUnifiedLogUseCase measureUnifiedLogUseCase;
    private final MeasureIntermediateAccountValidator measureIntermediateAccountValidator;
    private final NodeMeasureTemporarySaveLookupActiveValidator nodeMeasureTemporarySaveLookupActiveValidator;

    @Override
    public Long saveTemporary(SaveNodeMeasureTemporaryIL1Request request) {
        // 수정자 ID
        String regId = ContextInfoUtil.getContextMemberNoToString();
        log.info("saveTemporary start: measureId={}, requesterId={}", request.getMeasureId(), regId);
        // measure 존재 여부 조회, 없으면 예외
        NodeMeasure measure = getMeasureOrThrow(request.getMeasureId());
        log.info("measure: {}", measure);
        // 레벨별 접근 권한 검증(IL1=measureOwner 또는 PMO/Admin, IL2 이상=PMO/Admin만)
        validateTemporarySavePermissionByLevel(measure);
        // IL1 임시저장 API는 IL0에서 호출 불가
        validateNotIL0(measure);

        // IL2를 기점으로 분기: IL1 플로우 vs IL2 이상 플로우 (IL0은 위 validateNotIL0에서 이미 차단됨)
        MeasureLevelCode levelCode = MeasureLevelCode.fromCode(measure.getMeasureLevelCode());
        log.info("saveTemporary level routing: measureId={}, levelCode={}", measure.getId(), levelCode);
        return switch (levelCode) {
            case IL1 -> executeForIL1(request, measure, regId);
            default -> executeForIL2OrAbove(request, measure, regId);
        };
    }

    /** IL1 전용: 필수값 검증 없음. 공통 저장만 수행, SysLog 미저장. */
    private Long executeForIL1(SaveNodeMeasureTemporaryIL1Request request, NodeMeasure measure, String regId) {
        log.info("executeForIL1: measureId={}, requesterId={}", measure.getId(), regId);
        // 공통: IL1 스키마 update + task plan + potential plan 저장
        applyCommonTemporarySave(request, measure, regId);
        return measure.getId();
    }

    /** IL2 이상 전용: 전체 필수값 검증. 공통 저장 후 Process(02) 임시저장 SysLog(DETAILING_PLAN) 저장. measure 필드 변경 시 이력 UseCase 호출. */
    private Long executeForIL2OrAbove(SaveNodeMeasureTemporaryIL1Request request, NodeMeasure measure, String regId) {
        log.info("executeForIL2OrAbove start: measureId={}, levelCode={}, requesterId={}",
                measure.getId(), measure.getMeasureLevelCode(), regId);
        // IL2+ 호출 시 요청 필드 전체 필수(customized, frequency, account, description, assumption, taskPlanList, potentialPlanList)
        validateAllDataRequiredForIL1(request);
        String toCurrencyCode = resolveCurrencyCode(request.getCurrency());
        // measure 업데이트 전에 변경 여부 감지 (이력 UseCase는 호출 전에 이미 업데이트되므로 비교 불가)
        MeasureTemporarySaveChangeFlags changeFlags = detectMeasureFieldChanges(measure, request, toCurrencyCode);
        // TASK 연동용: 저장 전 기존 plan 목록 + 값 스냅샷 (수정 건 prev 비교용)
        List<MeasureTaskPlan> existingPlansBeforeSave = measureTaskPlanCommandPort.hasAnyByNodeMeasureId(measure.getId())
                ? measureTaskPlanQueryPort.findByNodeMeasureId(measure.getId())
                : Collections.emptyList();
        // IL2+ 수정 시 신규 task plan의 trackingId는 기존 최대 trackingId보다 작아질 수 없다.
        validateNewTaskPlanTrackingIdNotLowerThanExistingMax(request.getTaskPlanList(), existingPlansBeforeSave);
        // applyCommonTemporarySave 가 같은 영속 컨텍스트의 MeasureTaskPlan 을 갱신하면, 저장 후에는
        // existingPlansBeforeSave 의 엔티티 참조도 이미 새 값으로 바뀌어 수정 건이 "변경 없음"으로 판정된다.
        // 반드시 저장 직전에 DTO로 필드값만 복사해 둔다.
        Map<Long, TaskPlanDateSnapshot> taskPlanFrozenBeforeSave = freezeTaskPlanSnapshots(existingPlansBeforeSave);
        // POTENTIAL 연동용: 저장 전 기존 potential plan 스냅샷 (수정 건 prev 비교용)
        List<MeasurePotentialPlan> existingPotentialPlansBeforeSave =
                measurePotentialPlanCommandPort.hasAnyByNodeMeasureId(measure.getId())
                        ? measurePotentialPlanQueryPort.findByNodeMeasureId(measure.getId())
                        : Collections.emptyList();
        log.info("executeForIL2OrAbove snapshots: measureId={}, taskPlanBeforeCount={}, potentialPlanBeforeCount={}",
                measure.getId(), existingPlansBeforeSave.size(), existingPotentialPlansBeforeSave.size());

        // POTENTIAL 연동용: 저장 전 기존 currency 캡처 (applyCommonTemporarySave 이후 entity가 동기화되면 old 값을 읽을 수 없음)
        String fromCurrencyCode = measure.getCurrencyCode();

        // 공통: IL1 스키마 update + task plan + potential plan 저장 (measure 테이블 업데이트)
        applyCommonTemporarySave(request, measure, regId);
        // applyMeasureTemporarySave() is a bulk update path. Keep managed entity in sync
        // so subsequent reads in the same transaction use the new currency.
        measure.setCurrencyCode(toCurrencyCode);

        // MEASURE - UPDATE[ACT/FC] 연동
        // frequency/customized/description/assumption 4개 필드 변경 시에만 이력·로그 UseCase 호출
        boolean isVersionManaged = resolveVersionManagedForTemporarySave(measure, changeFlags);
        recordTemporarySaveHistoryLogIfNeeded(measure, request, regId, changeFlags, isVersionManaged);

        // TASK - UPDATE[ACT/FC] 연동: 수정·추가 건만 Map<taskPlanId, prev/current>로 UseCase 호출 (action·startDate·endDate 변경 건만)
        updateTaskPlanDatesForIL2(measure.getId(), request.getTaskPlanList(), taskPlanFrozenBeforeSave);

        // POTENTIAL - UPDATE[ACT/FC] 연동: measureId·from/to 통화·수정·추가 건 Map 한 번에 UseCase 호출 (accountCode/accountName 변경 시 수정, 신규 시 detailList 포함)
        log.info("updatePotentialPlansForIL2 currency trace(before-call): measureId={}, fromCurrencyCode={}, toCurrencyCode={}",
                measure.getId(), fromCurrencyCode, toCurrencyCode);
        updatePotentialPlansForIL2(measure.getId(), fromCurrencyCode, toCurrencyCode,
                request.getPotentialPlanList(), existingPotentialPlansBeforeSave);

        // IL2 이상일 때만 Process(02) 임시저장 시스템로그 저장(detail=DETAILING_PLAN)
        saveTemporarySaveSysLogIfNeeded(measure.getMeasureLevelCode(), measure.getNodeBusinessId(), measure.getId());
        log.info("executeForIL2OrAbove done: measureId={}", measure.getId());
        return measure.getId();
    }

    /** IL2 임시저장 시 measure 6개 필드 대비 요청값 변경 여부 감지 (업데이트 전 호출) */
    private MeasureTemporarySaveChangeFlags detectMeasureFieldChanges(
            NodeMeasure measure, SaveNodeMeasureTemporaryIL1Request request, String toCurrencyCode) {
        MeasureTemporarySaveChangeFlags flags = new MeasureTemporarySaveChangeFlags();
        flags.setChangedFrequency(!Objects.equals(measure.getMeasureFrequencyCode(), request.getMeasureFrequencyCode()));
        flags.setChangedCustomized(!Objects.equals(measure.getMeasureCustomizedCode(), request.getMeasureCustomizedCode()));
        flags.setChangedDescription(!Objects.equals(measure.getDescription(), request.getDescription()));
        flags.setChangedAssumption(!Objects.equals(measure.getAssumptionOfMeasure(), request.getAssumptionOfMeasure()));
        flags.setChangedCurrency(!Objects.equals(measure.getCurrencyCode(), toCurrencyCode));
        flags.setChangedMeasureAccount(!Objects.equals(measure.getMeasureAccountCode(), request.getMeasureAccountCode()));
        return flags;
    }

    /** IL2 이상: 수정·추가된 Task Plan만 Map<taskPlanId, prev/current>로 구성해 계획일 업데이트 UseCase 호출. remarks 제외, action·startDate·endDate 변경 건만 포함. */
    private void updateTaskPlanDatesForIL2(Long measureId, List<TaskPlanItemRequest> taskPlanList,
            Map<Long, TaskPlanDateSnapshot> taskPlanFrozenBeforeSave) {

        log.info("updateTaskPlanDatesForIL2 start: measureId={}, taskPlanRequestCount={}, frozenBeforeSaveCount={}, currencyChanged={}",
                 measureId, taskPlanList, taskPlanFrozenBeforeSave);
        if (taskPlanList == null || taskPlanList.isEmpty()) {
            return;
        }
        Map<Long, TaskPlanDateChangeDto> changes = buildTaskPlanDateChanges(
                measureId, taskPlanList, taskPlanFrozenBeforeSave);
        if (changes.isEmpty()) {
            return;
        }
        log.info("updateTaskPlanDatesForIL2: measureId={}, changeCount={}", measureId, changes.size());
        taskPlanDateUpdateUseCase.updateTaskPlanDate(measureId, changes);
    }

    /**
     * TASK 계획일 연동용 변경 Map 구성.
     * <ul>
     *   <li>수정 건: 저장 전 기존 plan과 요청을 비교해 action/startDate/endDate 중 하나라도 다를 때만 포함 (prev·current 모두 설정)</li>
     *   <li>신규 건: prev=null, current만 설정. 저장 후 생성된 plan의 taskPlanId는 trackingId로 매칭해 사용</li>
     * </ul>
     * remarks는 plan에서 받지 않으므로 비교·전달 대상에 포함하지 않음.
     * <p>수정 건 prev는 반드시 {@code taskPlanFrozenBeforeSave}를 쓴다. (저장 후에는 영속 엔티티가 이미 갱신되어 동일 참조로는 비교 불가)</p>
     */
    private Map<Long, TaskPlanDateChangeDto> buildTaskPlanDateChanges(Long measureId,
            List<TaskPlanItemRequest> taskPlanList, Map<Long, TaskPlanDateSnapshot> taskPlanFrozenBeforeSave) {
        Set<Long> existingIds = taskPlanFrozenBeforeSave.keySet();

        List<MeasureTaskPlan> afterSavePlans = measureTaskPlanQueryPort.findByNodeMeasureId(measureId);
        List<MeasureTaskPlan> newPlans = afterSavePlans.stream()
                .filter(p -> !existingIds.contains(p.getId()))
                .collect(Collectors.toList());

        Map<Long, TaskPlanDateChangeDto> result = new LinkedHashMap<>();
        for (TaskPlanItemRequest item : taskPlanList) {
            Long taskPlanId = item.getTaskPlanId();

            if (isExistingPlan(taskPlanId, existingIds)) {
                TaskPlanDateSnapshot prevSnap = taskPlanFrozenBeforeSave.get(taskPlanId);
                if (prevSnap == null) {
                    continue;
                }

                if (!isTaskPlanChanged(prevSnap, item)) {
                    continue;
                }

                TaskPlanDateSnapshot current = snapshotFromRequest(item, taskPlanId);
                TaskPlanDateChangeDto dto = new TaskPlanDateChangeDto();
                dto.setPrev(copyTaskPlanDateSnapshot(prevSnap));
                dto.setCurrent(current);
                result.put(taskPlanId, dto);
            } else {
                MeasureTaskPlan newPlan = findAndRemoveNewPlanByTrackingId(newPlans, item.getTrackingId());
                if (newPlan != null) {
                    TaskPlanDateChangeDto dto = new TaskPlanDateChangeDto();
                    dto.setPrev(null);
                    dto.setCurrent(snapshotFromRequest(item, newPlan.getId()));
                    result.put(newPlan.getId(), dto);
                }
            }
        }
        return result;
    }

    private TaskPlanDateSnapshot snapshotFromPlan(MeasureTaskPlan plan) {
        TaskPlanDateSnapshot s = new TaskPlanDateSnapshot();
        s.setTaskPlanId(plan.getId());
        s.setAction(plan.getAction());
        s.setStartDate(plan.getStartDate());
        s.setEndDate(plan.getEndDate());
        s.setTrackingId(plan.getTrackingId());
        return s;
    }

    /** 저장 전 plan 행의 action·일자·trackingId 를 엔티티와 분리된 DTO 맵으로 고정한다. */
    private Map<Long, TaskPlanDateSnapshot> freezeTaskPlanSnapshots(List<MeasureTaskPlan> plans) {
        Map<Long, TaskPlanDateSnapshot> map = new LinkedHashMap<>();
        if (plans == null) {
            return map;
        }
        for (MeasureTaskPlan p : plans) {
            if (p != null && p.getId() != null) {
                map.put(p.getId(), snapshotFromPlan(p));
            }
        }
        return map;
    }

    private static TaskPlanDateSnapshot copyTaskPlanDateSnapshot(TaskPlanDateSnapshot src) {
        TaskPlanDateSnapshot s = new TaskPlanDateSnapshot();
        s.setTaskPlanId(src.getTaskPlanId());
        s.setAction(src.getAction());
        s.setStartDate(src.getStartDate());
        s.setEndDate(src.getEndDate());
        s.setTrackingId(src.getTrackingId());
        return s;
    }

    private TaskPlanDateSnapshot snapshotFromRequest(TaskPlanItemRequest req, Long taskPlanId) {
        TaskPlanDateSnapshot s = new TaskPlanDateSnapshot();
        s.setTaskPlanId(taskPlanId);
        s.setAction(req.getName());
        s.setStartDate(req.getStartDate());
        s.setEndDate(req.getEndDate());
        s.setTrackingId(req.getTrackingId());
        return s;
    }

    private boolean isExistingPlan(Long taskPlanId, Set<Long> existingIds) {
        return taskPlanId != null && existingIds.contains(taskPlanId);
    }

    private boolean isTaskPlanChanged(TaskPlanDateSnapshot prev, TaskPlanItemRequest req) {
        return !Objects.equals(prev.getAction(), req.getName())
                || !Objects.equals(prev.getStartDate(), req.getStartDate())
                || !Objects.equals(prev.getEndDate(), req.getEndDate());
    }

    private MeasureTaskPlan findAndRemoveNewPlanByTrackingId(List<MeasureTaskPlan> newPlans, Integer trackingId) {
        for (int i = 0; i < newPlans.size(); i++) {
            if (Objects.equals(newPlans.get(i).getTrackingId(), trackingId)) {
                return newPlans.remove(i);
            }
        }
        return null;
    }

    /** IL2 이상: POTENTIAL 수정·추가 건만 Map<potentialPlanId, prev/current>로 구성해 measureId·from/to 통화와 함께 UseCase 호출. */
    private void updatePotentialPlansForIL2(Long measureId, String fromCurrencyCode, String toCurrencyCode,
            List<PotentialPlanItemRequest> potentialPlanList, List<MeasurePotentialPlan> existingPotentialPlansBeforeSave) {
        log.info("updatePotentialPlansForIL2: measureId={}, fromCurrencyCode={}, toCurrencyCode={}, changeCount={}",
                 measureId, fromCurrencyCode, toCurrencyCode, null);
        if (potentialPlanList == null || potentialPlanList.isEmpty()) {
            return;
        }
        Map<Long, PotentialPlanChangeDto> changes = buildPotentialPlanChanges(
                measureId, potentialPlanList, existingPotentialPlansBeforeSave);

        log.info("updatePotentialPlansForIL2: measureId={}, fromCurrencyCode={}, toCurrencyCode={}, changeCount={}",
                 measureId, fromCurrencyCode, toCurrencyCode, changes.size());

        if (changes.isEmpty() && Objects.equals(fromCurrencyCode, toCurrencyCode)) {
            return;
        }
        log.info("updatePotentialPlansForIL2: measureId={}, fromCurrencyCode={}, toCurrencyCode={}, changeCount={}",
                measureId, fromCurrencyCode, toCurrencyCode, changes.size());
        PotentialPlanUpdateCommand command = new PotentialPlanUpdateCommand();
        command.setMeasureId(measureId);
        command.setFromCurrencyCode(fromCurrencyCode);
        command.setToCurrencyCode(toCurrencyCode);
        command.setChanges(changes);
        potentialPlanUpdateUseCase.updatePotentialPlan(command);
    }

    /**
     * POTENTIAL 연동용 변경 Map 구성.
     * <ul>
     *   <li>수정 건: potentialPlanId가 기존과 동일할 때 accountCode/accountName(null 가능) 중 하나라도 다르면 포함 (prev·current 모두, current에 detailList 미포함)</li>
     *   <li>신규 건: potentialPlanId가 신규일 때 prev=null, current에 accountCode/accountName/detailList 포함. trackingId는 미포함.</li>
     * </ul>
     */
    private Map<Long, PotentialPlanChangeDto> buildPotentialPlanChanges(Long measureId,
            List<PotentialPlanItemRequest> potentialPlanList, List<MeasurePotentialPlan> existingPotentialPlansBeforeSave) {
        Set<Long> existingIds = existingPotentialPlansBeforeSave.stream()
                .map(MeasurePotentialPlan::getId)
                .collect(Collectors.toSet());
        Map<Long, MeasurePotentialPlan> existingById = existingPotentialPlansBeforeSave.stream()
                .collect(Collectors.toMap(MeasurePotentialPlan::getId, p -> p));

        List<MeasurePotentialPlan> afterSavePlans = measurePotentialPlanQueryPort.findByNodeMeasureId(measureId);
        List<MeasurePotentialPlan> newPlans = afterSavePlans.stream()
                .filter(p -> !existingIds.contains(p.getId()))
                .collect(Collectors.toList());

        Map<Long, PotentialPlanChangeDto> result = new LinkedHashMap<>();
        for (PotentialPlanItemRequest item : potentialPlanList) {
            Long potentialPlanId = item.getPotentialPlanId();
            boolean isModified = potentialPlanId != null && existingIds.contains(potentialPlanId);

            if (isModified) {
                MeasurePotentialPlan prevPlan = existingById.get(potentialPlanId);
                boolean accountChanged = !Objects.equals(prevPlan.getMeasureAccountCode(), item.getAccountCode())
                        || !Objects.equals(prevPlan.getMeasureAccountName(), item.getAccountName());
                if (!accountChanged) {
                    continue;
                }
                PotentialPlanChangeSnapshot prev = snapshotFromPotentialPlan(prevPlan);
                PotentialPlanChangeSnapshot current = snapshotFromPotentialRequest(item, potentialPlanId, true);
                PotentialPlanChangeDto dto = new PotentialPlanChangeDto();
                dto.setPrev(prev);
                dto.setCurrent(current);
                result.put(potentialPlanId, dto);
            } else {
                MeasurePotentialPlan newPlan = findAndRemoveNewPotentialPlanByAccount(newPlans, item.getAccountCode(), item.getAccountName());
                if (newPlan != null) {
                    PotentialPlanChangeDto dto = new PotentialPlanChangeDto();
                    dto.setPrev(null);
                    dto.setCurrent(snapshotFromPotentialRequest(item, newPlan.getId(), true));
                    result.put(newPlan.getId(), dto);
                }
            }
        }
        return result;
    }

    private PotentialPlanChangeSnapshot snapshotFromPotentialPlan(MeasurePotentialPlan plan) {
        PotentialPlanChangeSnapshot s = new PotentialPlanChangeSnapshot();
        s.setPotentialPlanId(plan.getId());
        s.setAccountCode(plan.getMeasureAccountCode());
        s.setAccountName(plan.getMeasureAccountName());
        s.setDetailList(null);
        return s;
    }

    /** includeDetailList: true면 신규 건용(current에 detailList 포함), false면 수정 건용(current에 detailList 미포함) */
    private PotentialPlanChangeSnapshot snapshotFromPotentialRequest(PotentialPlanItemRequest req, Long potentialPlanId,
            boolean includeDetailList) {
        PotentialPlanChangeSnapshot s = new PotentialPlanChangeSnapshot();
        s.setPotentialPlanId(potentialPlanId);
        s.setAccountCode(req.getAccountCode());
        s.setAccountName(req.getAccountName());
        s.setDetailList(includeDetailList ? req.getDetailList() : null);
        return s;
    }

    /** accountCode로 매칭. accountName이 null이면 accountCode만 보고, null이 아니면 accountCode+accountName 둘 다 일치할 때만 매칭. */
    private MeasurePotentialPlan findAndRemoveNewPotentialPlanByAccount(List<MeasurePotentialPlan> newPlans,
            String accountCode, String accountName) {
        for (int i = 0; i < newPlans.size(); i++) {
            MeasurePotentialPlan p = newPlans.get(i);
            if (!Objects.equals(p.getMeasureAccountCode(), accountCode)) {
                continue;
            }
            if (StringUtils.hasText(accountName) && !Objects.equals(p.getMeasureAccountName(), accountName)) {
                continue;
            }
            return newPlans.remove(i);
        }
        return null;
    }

    /** frequency/customized/description/assumption 4개 필드 중 변경된 경우에만 이력·로그 UseCase 호출 */
    private void recordTemporarySaveHistoryLogIfNeeded(NodeMeasure measure, SaveNodeMeasureTemporaryIL1Request request,
            String regId, MeasureTemporarySaveChangeFlags changeFlags, boolean isVersionManaged) {
        /** frequency, customized, measure description, Assumption of Measure 4개 중 하나라도 변경되었는지 */
        if (!changeFlags.isAnyOfFourFieldsForHistoryChanged()) {
            log.info("recordTemporarySaveHistoryLogIfNeeded skipped: measureId={}", measure.getId());
            return;
        }
        log.info("recordTemporarySaveHistoryLogIfNeeded: measureId={}, isVersionManaged={}, changedFrequency={}, changedCustomized={}, changedDescription={}, changedAssumption={}",
                measure.getId(),
                isVersionManaged,
                changeFlags.isChangedFrequency(),
                changeFlags.isChangedCustomized(),
                changeFlags.isChangedDescription(),
                changeFlags.isChangedAssumption());

        MeasureTemporarySaveHistoryLogCommand historyLogCommand = buildTemporarySaveHistoryLogCommand(
                measure.getId(), measure.getNodeBusinessId(), measure.getMeasureLevelCode(), regId,
                request.getMeasureFrequencyCode(), request.getMeasureCustomizedCode(), request.getDescription(),
                request.getAssumptionOfMeasure(),
                changeFlags.isChangedFrequency(), changeFlags.isChangedCustomized(), changeFlags.isChangedDescription(),
                changeFlags.isChangedAssumption());

        NodeMeasureHistoryChangeCommand historyCommand = NodeMeasureHistoryChangeCommandMapper
                .fromIL1TemporarySave(measure, historyLogCommand);

        if (isVersionManaged) {
            measureUnifiedLogUseCase.updateMeasureInfoLogWithVersion(
                    measure.getId(),
                    historyCommand,
                    regId);
            return;
        }

        measureUnifiedLogUseCase.updateMeasureInfoLogWithoutVersion(
                measure.getId(),
                historyCommand,
                regId);
    }

    /**
     * IL2+ 이고 version 트리거 4개 필드 변경이 있을 때만 version 관리 경로를 사용한다.
     */
    private boolean resolveVersionManagedForTemporarySave(NodeMeasure measure, MeasureTemporarySaveChangeFlags changeFlags) {
        boolean isIL2OrAbove = measure != null
                && measure.getMeasureLevelCode() != null
                && measure.getMeasureLevelCode().compareTo(MeasureLevelCode.IL2.getCode()) >= 0;
        return isIL2OrAbove && changeFlags != null && changeFlags.isAnyOfFourFieldsForHistoryChanged();
    }

    /** IL2 임시저장 이력·로그용 Command 생성 (4개 필드 적용값 + 변경 플래그) */
    private MeasureTemporarySaveHistoryLogCommand buildTemporarySaveHistoryLogCommand(
            Long measureId, Long nodeBusinessId, String measureLevelCode, String requesterId,
            String measureFrequencyCode, String measureCustomizedCode, String description, String assumptionOfMeasure,
            boolean isChangedFrequency, boolean isChangedCustomized, boolean isChangedDescription,
            boolean isChangedAssumptionOfMeasure) {
        MeasureTemporarySaveHistoryLogCommand command = new MeasureTemporarySaveHistoryLogCommand();
        command.setMeasureId(measureId);
        command.setNodeBusinessId(nodeBusinessId);
        command.setMeasureLevelCode(measureLevelCode);
        command.setRequesterId(requesterId);
        command.setMeasureFrequencyCode(measureFrequencyCode);
        command.setMeasureCustomizedCode(measureCustomizedCode);
        command.setDescription(description);
        command.setAssumptionOfMeasure(assumptionOfMeasure);
        command.setChangedFrequency(isChangedFrequency);
        command.setChangedCustomized(isChangedCustomized);
        command.setChangedDescription(isChangedDescription);
        command.setChangedAssumptionOfMeasure(isChangedAssumptionOfMeasure);
        return command;
    }


    /**
     * 공통 임시저장 처리: IL1 measure 컬럼 update → task plan 삭제/수정/추가 → potential plan(및 detail) 삭제/수정/추가.
     */
    private void applyCommonTemporarySave(SaveNodeMeasureTemporaryIL1Request request, NodeMeasure measure, String regId) {
        Long measureId = measure.getId();
        log.info("applyCommonTemporarySave start: measureId={}, requesterId={}", measureId, regId);
        nodeMeasureTemporarySaveLookupActiveValidator.validateIl1Request(measure.getNodeBusinessId(), request);
        // 계정 코드 검증은 Potential Plan 행에 대해서만 수행. potentialPlanList 가 null 이면 스킵(빈 리스트 [] 는 검증 대상)
        if (request.getPotentialPlanList() != null) {
            measureIntermediateAccountValidator.assertNoDuplicatePotentialPlanAccounts(
                    toPotentialPlanCheckRows(request.getPotentialPlanList()));
            measureIntermediateAccountValidator.validate(
                    measure.getNodeBusinessId(), collectPotentialPlanAccountCodesOnly(request));
        }
        // TASK 목록 trackingId 중복 검증(같은 measure 내 중복 불가)
        validateTaskPlanListTrackingIdsNoDuplicate(request.getTaskPlanList());
        // 1) MEASURE 임시저장 컬럼 업데이트
        applyMeasureTemporarySave(request, measureId, regId);
        // 2) TASK 계획 저장(기존 있으면 diff 저장, 없으면 일괄 insert)
        applyTaskTemporarySave(request, measureId, regId);
        // 3) POTENTIAL 계획/상세 저장(기존 있으면 diff 저장, 없으면 일괄 insert)
        applyPotentialTemporarySave(request, measureId, regId);
        log.info("applyCommonTemporarySave done: measureId={}", measureId);
    }

    /** Potential Plan 행의 accountCode만 (중계정 검증용) */
    private List<String> collectPotentialPlanAccountCodesOnly(SaveNodeMeasureTemporaryIL1Request request) {
        List<String> codes = new ArrayList<>();
        if (request.getPotentialPlanList() == null) {
            return codes;
        }
        for (PotentialPlanItemRequest plan : request.getPotentialPlanList()) {
            if (plan != null && StringUtils.hasText(plan.getAccountCode())) {
                codes.add(plan.getAccountCode());
            }
        }
        return codes;
    }

    private List<PotentialPlanAccountCheckRow> toPotentialPlanCheckRows(List<PotentialPlanItemRequest> planList) {
        if (planList == null || planList.isEmpty()) {
            return List.of();
        }
        List<PotentialPlanAccountCheckRow> rows = new ArrayList<>();
        for (PotentialPlanItemRequest plan : planList) {
            if (plan == null) {
                continue;
            }
            rows.add(new PotentialPlanAccountCheckRow(plan.getAccountCode(), plan.getAccountName()));
        }
        return rows;
    }

    /** MEASURE 임시저장: IL1 스키마 기준 measure 컬럼 업데이트 */
    private void applyMeasureTemporarySave(SaveNodeMeasureTemporaryIL1Request request, Long measureId, String regId) {
        // 통화 코드: 미입력 시 KRW
        String currencyCode = resolveCurrencyCode(request.getCurrency());
        nodeMeasureCommandPort.updateTemporaryForIL1(
                measureId,
                request.getMeasureCustomizedCode(),
                request.getMeasureFrequencyCode(),
                request.getMeasureAccountCode(),
                request.getDescription(),
                request.getAssumptionOfMeasure(),
                currencyCode,
                regId
        );
    }

    /** TASK 임시저장: 기존 유무에 따라 diff 저장 또는 일괄 insert */
    private void applyTaskTemporarySave(SaveNodeMeasureTemporaryIL1Request request, Long measureId, String regId) {
        List<TaskPlanSaveCommand> taskCommands = toTaskPlanSaveCommands(request.getTaskPlanList());
        if (measureTaskPlanCommandPort.hasAnyByNodeMeasureId(measureId)) {
            saveTaskPlans(measureId, taskCommands, regId);
            return;
        }
        measureTaskPlanCommandPort.insertAll(measureId, taskCommands, regId);
    }

    /** POTENTIAL 임시저장: 기존 유무에 따라 diff 저장 또는 일괄 insert */
    private void applyPotentialTemporarySave(SaveNodeMeasureTemporaryIL1Request request, Long measureId, String regId) {
        List<PotentialPlanSaveCommand> potentialCommands = toPotentialPlanSaveCommands(request.getPotentialPlanList());
        if (measurePotentialPlanCommandPort.hasAnyByNodeMeasureId(measureId)) {
            savePotentialPlans(measureId, potentialCommands, regId);
            return;
        }
        measurePotentialPlanCommandPort.insertAll(measureId, potentialCommands, regId);
    }

    /**
     * 한 Measure에 속한 Task plan 간 trackingId 중복 불가({@link TaskValidator}).
     * {@code null} trackingId 행은 중복 판정에서 제외한다.
     */
    private void validateTaskPlanListTrackingIdsNoDuplicate(List<TaskPlanItemRequest> taskPlanList) {
        if (taskPlanList == null || taskPlanList.isEmpty()) {
            return;
        }
        List<TaskPlanItemRequest> items = taskPlanList.stream().filter(Objects::nonNull).toList();
        if (items.isEmpty()) {
            return;
        }
        Map<String, List<Integer>> dups = TaskValidator.findDuplicateTrackingIds(
                items,
                item -> item.getTrackingId() == null ? null : String.valueOf(item.getTrackingId()));
        if (!dups.isEmpty()) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    /**
     * IL2+ 수정 시 신규 task plan의 trackingId는 기존 plan의 최대 trackingId보다 작을 수 없다.
     * 신규 기준: taskPlanId가 null이거나 기존 plan id 집합에 없는 요청 항목.
     */
    private void validateNewTaskPlanTrackingIdNotLowerThanExistingMax(
            List<TaskPlanItemRequest> taskPlanList, List<MeasureTaskPlan> existingPlansBeforeSave) {
        if (taskPlanList == null || taskPlanList.isEmpty() || existingPlansBeforeSave == null || existingPlansBeforeSave.isEmpty()) {
            return;
        }

        Integer existingMaxTrackingId = existingPlansBeforeSave.stream()
                .map(MeasureTaskPlan::getTrackingId)
                .filter(Objects::nonNull)
                .max(Integer::compareTo)
                .orElse(null);
        if (existingMaxTrackingId == null) {
            return;
        }

        Set<Long> existingPlanIds = existingPlansBeforeSave.stream()
                .map(MeasureTaskPlan::getId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        for (TaskPlanItemRequest item : taskPlanList) {
            if (item == null || item.getTrackingId() == null) {
                continue;
            }
            boolean isNewPlan = item.getTaskPlanId() == null || !existingPlanIds.contains(item.getTaskPlanId());
            if (isNewPlan && item.getTrackingId() < existingMaxTrackingId) {
                log.warn("Invalid task plan trackingId order. newTrackingId={}, existingMaxTrackingId={}, taskPlanId={}",
                        item.getTrackingId(), existingMaxTrackingId, item.getTaskPlanId());
                throw new CustomApiException(BaseErrorCode.TASK_PLAN_TRACKING_ID_ORDER_INVALID);
            }
        }
    }

    /** 통화 코드 해석: null/blank면 KRW, 아니면 CurrencyCode 검증 후 코드 반환 */
    private String resolveCurrencyCode(String currency) {
        if (!StringUtils.hasText(currency)) {
            return CurrencyCode.KRW.getCode();
        }
        try {
            return CurrencyCode.fromCode(currency).getCode();
        } catch (IllegalArgumentException e) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    /** measure 조회. 없으면 INVALID_REQUEST */
    private NodeMeasure getMeasureOrThrow(Long measureId) {
        return nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST));
    }

    /** IL1 임시저장 API는 IL0 measure에서 호출 불가. IL0이면 INVALID_REQUEST */
    private void validateNotIL0(NodeMeasure measure) {
        if (MeasureLevelCode.IL0.getCode().equals(measure.getMeasureLevelCode())) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    /**
     * 임시저장 접근 권한 검증.
     * IL1 = measureOwner 또는 해당 사업 PMO/Admin.
     * IL2 이상 = 해당 사업 PMO/Admin만.
     */
    private void validateTemporarySavePermissionByLevel(NodeMeasure measure) {
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        boolean isIL1 = MeasureLevelCode.IL1.getCode().equals(measure.getMeasureLevelCode());
        log.debug(
                "validateTemporarySavePermissionByLevel start. isIL1={}, currentUserId={}, measureOwnerId={}, nodeBusinessId={}",
                isIL1, currentUserId, measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        // IL1: owner면 통과
        if (isIL1 && currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            log.debug("validateTemporarySavePermissionByLevel pass: measure owner.");
            return;
        }
        // IL2 이상(또는 IL1이더라도 owner가 아닌 경우): PMO/Admin만 통과
        boolean isPmoOrAdmin = userBusinessRoleResolver.isPmoOrAdmin(currentUserId, measure.getNodeBusinessId());
        if (isPmoOrAdmin) {
            log.debug("validateTemporarySavePermissionByLevel pass: PMO/Admin role.");
            return;
        }
        log.warn(
                "validateTemporarySavePermissionByLevel unauthorized. isIL1={}, currentUserId={}, measureOwnerId={}, nodeBusinessId={}",
                isIL1, currentUserId, measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.NODE_UPDATE_UNAUTHORIZED);
    }

    /** IL2 이상일 때만: 요청 필드 및 내부 객체·필드 전체 필수. 하나라도 null/비어 있으면 INVALID_REQUEST */
    private void validateAllDataRequiredForIL1(SaveNodeMeasureTemporaryIL1Request request) {
        validateRootFieldsAllRequiredForIL1(request);
        validateTaskPlanListAllRequired(request.getTaskPlanList());
        validatePotentialPlanListAllRequired(request.getPotentialPlanList());
    }

    /** 루트 필드 전부 not null: customized, frequency, account, description, assumption, taskPlanList, potentialPlanList */
    private void validateRootFieldsAllRequiredForIL1(SaveNodeMeasureTemporaryIL1Request request) {
        if (!StringUtils.hasText(request.getMeasureCustomizedCode())
                || !StringUtils.hasText(request.getMeasureFrequencyCode())
                || !StringUtils.hasText(request.getMeasureAccountCode())
                || !StringUtils.hasText(request.getDescription())
                || !StringUtils.hasText(request.getAssumptionOfMeasure())
                || request.getTaskPlanList() == null
                || request.getPotentialPlanList() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    /** task plan 목록 내부: 요소 null 불가, 각 항목 name/startDate/endDate/trackingId 필수. remarks는 plan에서 미수신. */
    private void validateTaskPlanListAllRequired(List<TaskPlanItemRequest> taskPlanList) {
        if (taskPlanList == null) {
            return;
        }
        for (TaskPlanItemRequest item : taskPlanList) {
            if (item == null || !StringUtils.hasText(item.getName())
                    || item.getStartDate() == null || item.getEndDate() == null || item.getTrackingId() == null) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
        }
    }

    /** potential plan 목록 내부: 요소 null 불가, accountCode/detailList 필수. detail은 year만 필수, 월별·총합은 선택. */
    private void validatePotentialPlanListAllRequired(List<PotentialPlanItemRequest> potentialPlanList) {
        if (potentialPlanList == null) {
            return;
        }
        for (PotentialPlanItemRequest item : potentialPlanList) {
            if (item == null || !StringUtils.hasText(item.getAccountCode())
                    || item.getDetailList() == null) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
            for (PotentialPlanDetailItemRequest detail : item.getDetailList()) {
                if (detail == null || detail.getYear() == null) {
                    throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
                }
            }
        }
    }

    /** IL2 이상이고 businessId가 있을 때만 Process(02) 임시저장 SysLog 저장. detail = DETAILING_PLAN */
    private void saveTemporarySaveSysLogIfNeeded(String measureLevelCode, Long businessId, Long measureId) {
        // IL0/IL1이거나 businessId 없으면 SysLog 미저장
        boolean isIL2OrAbove = !MeasureLevelCode.IL0.getCode().equals(measureLevelCode)
                && !MeasureLevelCode.IL1.getCode().equals(measureLevelCode);
        if (!isIL2OrAbove || businessId == null) {
            return;
        }
        processTemporarySaveSystemLogUseCase.save(
                ProcessTemporarySaveDetailCode.DETAILING_PLAN,
                businessId,
                measureId);
    }

    /**
     * 기존 task plan 목록과 요청을 비교해 삭제/수정/추가를 결정한 뒤 command port 호출.
     */
    private void saveTaskPlans(Long measureId, List<TaskPlanSaveCommand> taskCommands, String regId) {
        List<MeasureTaskPlan> existingList = measureTaskPlanQueryPort.findByNodeMeasureId(measureId);
        Set<Long> idsInRequest = taskCommands.stream()
                .map(TaskPlanSaveCommand::getTaskPlanId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Set<Long> existingIds = existingList.stream().map(MeasureTaskPlan::getId).collect(Collectors.toSet());

        // 요청에 없는 기존 건 삭제
        for (MeasureTaskPlan plan : existingList) {
            if (!idsInRequest.contains(plan.getId())) {
                measureTaskPlanCommandPort.deletePlan(plan.getId());
            }
        }
        // 요청 건별로 기존 ID 있으면 update, 없으면 insert
        for (TaskPlanSaveCommand cmd : taskCommands) {
            if (cmd.getTaskPlanId() != null && existingIds.contains(cmd.getTaskPlanId())) {
                measureTaskPlanCommandPort.updatePlan(cmd.getTaskPlanId(), cmd, regId);
            } else {
                measureTaskPlanCommandPort.insertPlan(measureId, cmd, regId);
            }
        }
    }

    /**
     * 기존 potential plan 목록과 요청을 비교해 삭제/수정/추가를 결정한 뒤 command port 호출. detail id가 다른 plan 소속이면 검증 실패.
     */
    private void savePotentialPlans(Long measureId, List<PotentialPlanSaveCommand> potentialCommands, String regId) {
        List<MeasurePotentialPlan> existingList = measurePotentialPlanQueryPort.findByNodeMeasureId(measureId);
        Set<Long> idsInRequest = potentialCommands.stream()
                .map(PotentialPlanSaveCommand::getPotentialPlanId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());
        Set<Long> existingIds = existingList.stream().map(MeasurePotentialPlan::getId).collect(Collectors.toSet());

        // 요청에 없는 기존 plan 및 detail 일괄 삭제
        for (MeasurePotentialPlan plan : existingList) {
            if (!idsInRequest.contains(plan.getId())) {
                measurePotentialPlanCommandPort.deletePlanWithDetails(plan.getId());
            }
        }

        // 요청 건별: detail 소속 검증 후 기존 ID 있으면 update+detail 저장, 없으면 insert
        for (PotentialPlanSaveCommand cmd : potentialCommands) {
            validatePotentialPlanDetails(cmd.getPotentialPlanId(), cmd.getDetailList());
            List<PotentialPlanDetailSaveCommand> detailList = cmd.getDetailList() != null ? cmd.getDetailList() : Collections.emptyList();
            if (cmd.getPotentialPlanId() != null && existingIds.contains(cmd.getPotentialPlanId())) {
                measurePotentialPlanCommandPort.updatePlan(cmd.getPotentialPlanId(), cmd, regId);
                savePotentialPlanDetails(cmd.getPotentialPlanId(), detailList, regId);
            } else {
                measurePotentialPlanCommandPort.insertPlanWithDetails(measureId, cmd, detailList, regId);
            }
        }
    }

    /**
     * 기존 plan의 detail을 요청 기준으로 삭제/수정/추가 결정 후 command port 호출.
     */
    private void savePotentialPlanDetails(Long planId, List<PotentialPlanDetailSaveCommand> detailList, String regId) {
        List<MeasurePotentialPlanDetail> existingDetails = measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(planId);
        Set<Long> idsInRequest = detailList.stream()
                .map(PotentialPlanDetailSaveCommand::getPotentialPlanDetailId)
                .filter(id -> id != null)
                .collect(Collectors.toSet());

        // 요청에 없는 기존 detail 삭제
        for (MeasurePotentialPlanDetail d : existingDetails) {
            if (!idsInRequest.contains(d.getId())) {
                measurePotentialPlanCommandPort.deleteDetail(d.getId());
            }
        }
        // 요청 건별로 기존 ID 있으면 update, 없으면 insert
        for (PotentialPlanDetailSaveCommand detailCmd : detailList) {
            if (detailCmd.getPotentialPlanDetailId() != null) {
                measurePotentialPlanCommandPort.updateDetail(detailCmd.getPotentialPlanDetailId(), detailCmd, regId);
            } else {
                measurePotentialPlanCommandPort.insertDetail(planId, detailCmd, regId);
            }
        }
    }

    /** detail id가 해당 plan 소속인지 검증. 다른 plan 소속이면 INVALID_REQUEST */
    private void validatePotentialPlanDetails(Long planId, List<PotentialPlanDetailSaveCommand> detailList) {
        if (planId == null || detailList == null) {
            return;
        }
        for (PotentialPlanDetailSaveCommand detail : detailList) {
            if (detail.getPotentialPlanDetailId() == null) {
                continue;
            }
            measurePotentialPlanDetailQueryPort.findById(detail.getPotentialPlanDetailId()).ifPresent(d -> {
                if (!d.getMeasurePotentialPlanId().equals(planId)) {
                    log.warn("Potential plan detail id does not belong to this plan. detailId={}, planId={}",
                            detail.getPotentialPlanDetailId(), planId);
                    throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
                }
            });
        }
    }

    /** 요청 task plan 목록을 SaveCommand 목록으로 변환. null이면 빈 목록 */
    private List<TaskPlanSaveCommand> toTaskPlanSaveCommands(List<TaskPlanItemRequest> list) {
        if (list == null) {
            return Collections.emptyList();
        }
        return list.stream().map(this::toTaskPlanSaveCommand).collect(Collectors.toList());
    }

    /** 단건 task plan 요청 → SaveCommand. Plan 단계 task status는 null 가능 */
    private TaskPlanSaveCommand toTaskPlanSaveCommand(TaskPlanItemRequest req) {
        TaskPlanSaveCommand cmd = new TaskPlanSaveCommand();
        cmd.setTaskPlanId(req.getTaskPlanId());
        cmd.setName(req.getName());
        cmd.setTaskStatusCode(req.getTaskStatusCode());
        cmd.setStartDate(req.getStartDate());
        cmd.setEndDate(req.getEndDate());
        cmd.setTrackingId(req.getTrackingId());
        return cmd;
    }

    /** 요청 potential plan 목록을 SaveCommand 목록으로 변환. null이면 빈 목록 */
    private List<PotentialPlanSaveCommand> toPotentialPlanSaveCommands(List<PotentialPlanItemRequest> list) {
        if (list == null) {
            return Collections.emptyList();
        }
        return list.stream().map(this::toPotentialPlanSaveCommand).collect(Collectors.toList());
    }

    /** 단건 potential plan 요청 → SaveCommand( detail 리스트 포함 ) */
    private PotentialPlanSaveCommand toPotentialPlanSaveCommand(PotentialPlanItemRequest req) {
        PotentialPlanSaveCommand cmd = new PotentialPlanSaveCommand();
        cmd.setPotentialPlanId(req.getPotentialPlanId());
        cmd.setAccountCode(req.getAccountCode());
        cmd.setAccountName(req.getAccountName());
        if (req.getDetailList() != null) {
            cmd.setDetailList(req.getDetailList().stream().map(this::toPotentialPlanDetailSaveCommand).collect(Collectors.toList()));
        }
        return cmd;
    }

    /** 단건 potential plan detail 요청 → SaveCommand */
    private PotentialPlanDetailSaveCommand toPotentialPlanDetailSaveCommand(PotentialPlanDetailItemRequest req) {
        PotentialPlanDetailSaveCommand cmd = new PotentialPlanDetailSaveCommand();
        cmd.setPotentialPlanDetailId(req.getPotentialPlanDetailId());
        cmd.setYear(req.getYear());
        cmd.setAmountJan(req.getAmountJan());
        cmd.setAmountFeb(req.getAmountFeb());
        cmd.setAmountMar(req.getAmountMar());
        cmd.setAmountApr(req.getAmountApr());
        cmd.setAmountMay(req.getAmountMay());
        cmd.setAmountJun(req.getAmountJun());
        cmd.setAmountJul(req.getAmountJul());
        cmd.setAmountAug(req.getAmountAug());
        cmd.setAmountSep(req.getAmountSep());
        cmd.setAmountOct(req.getAmountOct());
        cmd.setAmountNov(req.getAmountNov());
        cmd.setAmountDec(req.getAmountDec());
        cmd.setTotalAmount(req.getTotalAmount());
        return cmd;
    }
}
