package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanDetailItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryIL1Request;
import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL1UseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanSaveCommand;
import com.lge.winx.biz.measure.potential.application.port.MeasurePotentialPlanCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.task.application.dto.TaskPlanSaveCommand;
import com.lge.winx.biz.measure.task.application.port.MeasureTaskPlanCommandPort;
import com.lge.winx.biz.syslog.application.enums.process.ProcessTemporarySaveDetailCode;
import com.lge.winx.biz.syslog.application.port.ProcessTemporarySaveSystemLogUseCase;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import org.springframework.util.StringUtils;
import java.util.Collections;
import java.util.List;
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
    private final UserBusinessQueryPort userBusinessQueryPort;

    @Override
    public Long saveTemporary(SaveNodeMeasureTemporaryIL1Request request) {
        // 수정자 ID
        String regId = ContextInfoUtil.getContextMemberNoToString();
        // measure 존재 여부 조회, 없으면 예외
        NodeMeasure measure = getMeasureOrThrow(request.getMeasureId());
        // 레벨별 접근 권한 검증(IL1=measureOwner 또는 PMO/Admin, IL2 이상=PMO/Admin만)
        validateTemporarySavePermissionByLevel(measure);
        // IL1 임시저장 API는 IL0에서 호출 불가
        validateNotIL0(measure);

        // IL2를 기점으로 분기: IL1 플로우 vs IL2 이상 플로우 (IL0은 위 validateNotIL0에서 이미 차단됨)
        boolean isIL2OrAbove = !MeasureLevelCode.IL1.getCode().equals(measure.getMeasureLevelCode());
        if (isIL2OrAbove) {
            return executeForIL2OrAbove(request, measure, regId);
        }
        return executeForIL1(request, measure, regId);
    }

    /** IL1 전용: 필수값 검증 없음. 공통 저장만 수행, SysLog 미저장. */
    private Long executeForIL1(SaveNodeMeasureTemporaryIL1Request request, NodeMeasure measure, String regId) {
        // 공통: IL1 스키마 update + task plan + potential plan 저장
        applyCommonTemporarySave(request, measure.getId(), regId);
        return measure.getId();
    }

    /** IL2 이상 전용: 전체 필수값 검증. 공통 저장 후 Process(02) 임시저장 SysLog(DETAILING_PLAN) 저장. */
    private Long executeForIL2OrAbove(SaveNodeMeasureTemporaryIL1Request request, NodeMeasure measure, String regId) {
        // IL2+ 호출 시 요청 필드 전체 필수(customized, frequency, account, description, assumption, taskPlanList, potentialPlanList)
        validateAllDataRequiredForIL1(request);
        // 공통: IL1 스키마 update + task plan + potential plan 저장
        applyCommonTemporarySave(request, measure.getId(), regId);
        // IL2 이상일 때만 Process(02) 임시저장 SysLog 저장(detail=DETAILING_PLAN)
        saveTemporarySaveSysLogIfNeeded(measure.getMeasureLevelCode(), measure.getNodeBusinessId(), measure.getId());
        return measure.getId();
    }

    /**
     * 공통 임시저장 처리: IL1 measure 컬럼 update → task plan 삭제/수정/추가 → potential plan(및 detail) 삭제/수정/추가.
     */
    private void applyCommonTemporarySave(SaveNodeMeasureTemporaryIL1Request request, Long measureId, String regId) {
        // IL1 스키마 기준 임시저장 컬럼 update
        nodeMeasureCommandPort.updateTemporaryForIL1(
                measureId,
                request.getMeasureCustomizedCode(),
                request.getMeasureFrequencyCode(),
                request.getMeasureAccountCode(),
                request.getDescription(),
                request.getAssumptionOfMeasure(),
                regId
        );

        // task plan: 기존 있으면 삭제/수정/추가, 없으면 일괄 insert
        List<TaskPlanSaveCommand> taskCommands = toTaskPlanSaveCommands(request.getTaskPlanList());
        if (measureTaskPlanCommandPort.hasAnyByNodeMeasureId(measureId)) {
            saveTaskPlans(measureId, taskCommands, regId);
        } else {
            measureTaskPlanCommandPort.insertAll(measureId, taskCommands, regId);
        }

        // potential plan(및 detail): 기존 있으면 삭제/수정/추가, 없으면 일괄 insert
        List<PotentialPlanSaveCommand> potentialCommands = toPotentialPlanSaveCommands(request.getPotentialPlanList());
        if (measurePotentialPlanCommandPort.hasAnyByNodeMeasureId(measureId)) {
            savePotentialPlans(measureId, potentialCommands, regId);
        } else {
            measurePotentialPlanCommandPort.insertAll(measureId, potentialCommands, regId);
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
     * IL0 = measureOwner 또는 해당 사업 PMO/Admin. IL1 이상 = PMO/Admin만.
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

    /** task plan 목록 내부: 요소 null 불가, 각 항목 name/startDate/endDate/trackingId not null */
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

    /** potential plan 목록 내부: 요소 null 불가, accountCode/trackingId/detailList 필수, detail 연·월·합계 전부 not null */
    private void validatePotentialPlanListAllRequired(List<PotentialPlanItemRequest> potentialPlanList) {
        if (potentialPlanList == null) {
            return;
        }
        for (PotentialPlanItemRequest item : potentialPlanList) {
            if (item == null || !StringUtils.hasText(item.getAccountCode())
                    || item.getTrackingId() == null || item.getDetailList() == null) {
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
            for (PotentialPlanDetailItemRequest detail : item.getDetailList()) {
                if (detail == null || detail.getYear() == null || detail.getTotalAmount() == null
                        || detail.getAmountJan() == null || detail.getAmountFeb() == null || detail.getAmountMar() == null
                        || detail.getAmountApr() == null || detail.getAmountMay() == null || detail.getAmountJun() == null
                        || detail.getAmountJul() == null || detail.getAmountAug() == null || detail.getAmountSep() == null
                        || detail.getAmountOct() == null || detail.getAmountNov() == null || detail.getAmountDec() == null) {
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

    /** 단건 task plan 요청 → SaveCommand. IL1 임시저장 시 task status는 01(시작) 고정 */
    private TaskPlanSaveCommand toTaskPlanSaveCommand(TaskPlanItemRequest req) {
        TaskPlanSaveCommand cmd = new TaskPlanSaveCommand();
        cmd.setTaskPlanId(req.getTaskPlanId());
        cmd.setName(req.getName());
        cmd.setTaskStatusCode(ComTaskStatusCode.STARTED.getCode());
        cmd.setStartDate(req.getStartDate());
        cmd.setEndDate(req.getEndDate());
        cmd.setRemarks(req.getRemarks());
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
        cmd.setTrackingId(req.getTrackingId());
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
