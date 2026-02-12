package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ApprovalHistoryDto;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationFinancialEffectResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationTaskResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureExecutionUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureExecutionService implements NodeMeasureExecutionUseCase {

    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;

    @Override
    public ExecutionSectionResponse getExecution(Long id, String lang) {
        ExecutionSectionResponse response = new ExecutionSectionResponse();
        response.setTasks(toTaskResponses(id));
        response.setFinancialEffects(toFinancialEffects(id));
        response.setApprovalHistories(measureApprovalHistoryQueryUseCase
                // IL2 의 승인 히스토리만 추출한다.
                .getApprovalHistoryByMeasureAndLevel(id, MeasureLevelCode.IL2.getCode(), lang)
                .stream()
                .map(ApprovalHistoryDto::from)
                .toList());
        return response;
    }

    private List<SpecificationTaskResponse> toTaskResponses(Long nodeMeasureId) {
        List<MeasureTask> tasks = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        if (tasks == null || tasks.isEmpty()) {
            return Collections.emptyList();
        }
        return tasks.stream()
                .map(this::toTaskResponse)
                .toList();
    }

    private SpecificationTaskResponse toTaskResponse(MeasureTask task) {
        SpecificationTaskResponse response = new SpecificationTaskResponse();
        response.setId(task.getId());
        response.setMeasureId(task.getNodeMeasureId());
        response.setTrackingId(String.valueOf(task.getTrackingId()));
        response.setActionPlan(task.getAction());
        response.setIssuesRemark(task.getRemarks());
        response.setStartDate(task.getStartDate());
        response.setEndDate(task.getEndDate());
        return response;
    }

    private List<SpecificationFinancialEffectResponse> toFinancialEffects(Long nodeMeasureId) {
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        if (potentials == null || potentials.isEmpty()) {
            return Collections.emptyList();
        }
        List<SpecificationFinancialEffectResponse> results = new ArrayList<>();
        for (MeasurePotential potential : potentials) {
            List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort
                    .findByMeasurePotentialId(potential.getId());
            if (details == null || details.isEmpty()) {
                continue;
            }
            for (MeasurePotentialDetail detail : details) {
                results.add(toFinancialEffect(potential, detail));
            }
        }
        return results;
    }

    private SpecificationFinancialEffectResponse toFinancialEffect(MeasurePotential potential, MeasurePotentialDetail detail) {
        SpecificationFinancialEffectResponse response = new SpecificationFinancialEffectResponse();
        response.setId(potential.getId());
        response.setDetailId(detail.getId());
        response.setMeasureId(potential.getNodeMeasureId());
        response.setTrackingId(String.valueOf(potential.getTrackingId()));
        response.setAccountCode(potential.getMeasureAccountCode());
        response.setAccountName(potential.getMeasureAccountName());
        response.setYear(detail.getYear());
        response.setJan(detail.getAmountJan());
        response.setFeb(detail.getAmountFeb());
        response.setMar(detail.getAmountMar());
        response.setApr(detail.getAmountApr());
        response.setMay(detail.getAmountMay());
        response.setJun(detail.getAmountJun());
        response.setJul(detail.getAmountJul());
        response.setAug(detail.getAmountAug());
        response.setSep(detail.getAmountSep());
        response.setOct(detail.getAmountOct());
        response.setNov(detail.getAmountNov());
        response.setDec(detail.getAmountDec());
        return response;
    }
}
