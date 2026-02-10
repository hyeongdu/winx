package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanDetailItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveNodeMeasureTemporaryIL1Request;
import com.lge.winx.biz.measure.nodemeasure.api.dto.TaskPlanItemRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureTemporarySaveIL1UseCase;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanDetailSaveCommand;
import com.lge.winx.biz.measure.potential.application.dto.PotentialPlanSaveCommand;
import com.lge.winx.biz.measure.potential.application.port.MeasurePotentialPlanCommandPort;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.task.application.dto.TaskPlanSaveCommand;
import com.lge.winx.biz.measure.task.application.port.MeasureTaskPlanCommandPort;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureTemporarySaveIL1Service implements NodeMeasureTemporarySaveIL1UseCase {

    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasureTaskPlanCommandPort measureTaskPlanCommandPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialPlanCommandPort measurePotentialPlanCommandPort;

    @Override
    public Long saveTemporary(SaveNodeMeasureTemporaryIL1Request request) {
        String regId = ContextInfoUtil.getContextMemberNoToString();
        Long measureId = request.getMeasureId();

        nodeMeasureCommandPort.updateTemporaryForIL1(
                measureId,
                request.getMeasureCustomizedCode(),
                request.getMeasureFrequencyCode(),
                request.getMeasureAccountCode(),
                request.getDescription(),
                request.getAssumptionOfMeasure(),
                regId
        );

        List<TaskPlanSaveCommand> taskCommands = toTaskPlanSaveCommands(request.getTaskPlanList());
        if (measureTaskPlanCommandPort.hasAnyByNodeMeasureId(measureId)) {
            saveTaskPlans(measureId, taskCommands, regId);
        } else {
            measureTaskPlanCommandPort.insertAll(measureId, taskCommands, regId);
        }

        List<PotentialPlanSaveCommand> potentialCommands = toPotentialPlanSaveCommands(request.getPotentialPlanList());
        if (measurePotentialPlanCommandPort.hasAnyByNodeMeasureId(measureId)) {
            savePotentialPlans(measureId, potentialCommands, regId);
        } else {
            measurePotentialPlanCommandPort.insertAll(measureId, potentialCommands, regId);
        }

        return measureId;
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

        for (MeasureTaskPlan plan : existingList) {
            if (!idsInRequest.contains(plan.getId())) {
                measureTaskPlanCommandPort.deletePlan(plan.getId());
            }
        }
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

        for (MeasurePotentialPlan plan : existingList) {
            if (!idsInRequest.contains(plan.getId())) {
                measurePotentialPlanCommandPort.deletePlanWithDetails(plan.getId());
            }
        }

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

        for (MeasurePotentialPlanDetail d : existingDetails) {
            if (!idsInRequest.contains(d.getId())) {
                measurePotentialPlanCommandPort.deleteDetail(d.getId());
            }
        }
        for (PotentialPlanDetailSaveCommand detailCmd : detailList) {
            if (detailCmd.getPotentialPlanDetailId() != null) {
                measurePotentialPlanCommandPort.updateDetail(detailCmd.getPotentialPlanDetailId(), detailCmd, regId);
            } else {
                measurePotentialPlanCommandPort.insertDetail(planId, detailCmd, regId);
            }
        }
    }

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

    private List<TaskPlanSaveCommand> toTaskPlanSaveCommands(List<TaskPlanItemRequest> list) {
        if (list == null) {
            return Collections.emptyList();
        }
        return list.stream().map(this::toTaskPlanSaveCommand).collect(Collectors.toList());
    }

    private TaskPlanSaveCommand toTaskPlanSaveCommand(TaskPlanItemRequest req) {
        TaskPlanSaveCommand cmd = new TaskPlanSaveCommand();
        cmd.setTaskPlanId(req.getTaskPlanId());
        cmd.setName(req.getName());
        cmd.setTaskStatusCode(ComTaskStatusCode.NOT_STARTED.getCode()); // IL1 임시 저장 시 task status는 외부 입력 없이 01(시작 전) 고정
        cmd.setStartDate(req.getStartDate());
        cmd.setEndDate(req.getEndDate());
        cmd.setRemarks(req.getRemarks());
        cmd.setTrackingId(req.getTrackingId());
        return cmd;
    }

    private List<PotentialPlanSaveCommand> toPotentialPlanSaveCommands(List<PotentialPlanItemRequest> list) {
        if (list == null) {
            return Collections.emptyList();
        }
        return list.stream().map(this::toPotentialPlanSaveCommand).collect(Collectors.toList());
    }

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
