package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ApprovalHistoryDto;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationRowResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.SpecificationTaskResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureExecutionUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.*;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.common.enums.ComTaskStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import com.lge.winx.common.enums.PotentialRowType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class NodeMeasureExecutionService implements NodeMeasureExecutionUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;

    @Override
    public ExecutionSectionResponse getExecution(Long id, String lang) {
        NodeMeasure nodeMeasure = nodeMeasureQueryPort.findById(id)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + id));

        ExecutionSectionResponse response = new ExecutionSectionResponse();
        response.setTasks(toTaskResponses(id));
        response.setFinancialEffects(toFinancialEffects(id));
        response.setApprovalHistories(measureApprovalHistoryQueryUseCase
                // IL2 의 승인 히스토리만 추출한다.
                .getApprovalHistoryByMeasureAndLevel(id, MeasureLevelCode.IL2.getCode(), lang)
                .stream()
                .map(ApprovalHistoryDto::from)
                .toList());
        response.setCurrency(nodeMeasure.getCurrencyCode());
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
        response.setStatusCode(task.getTaskStatusCode());
        response.setStatusName(ComTaskStatusCode.fromCode(task.getTaskStatusCode()).getName());
        response.setIssuesRemark(task.getRemarks());
        response.setStartDate(task.getStartDate());
        response.setEndDate(task.getEndDate());
        return response;
    }

    private List<RealizationRowResponse> toFinancialEffects(Long nodeMeasureId) {
        return List.of(
                buildPlanRow(nodeMeasureId),
                buildActFcRow(nodeMeasureId)
        );
    }

    /** PLAN 행: measure_potential_plan_detail 전체 월별 합산 */
    private RealizationRowResponse buildPlanRow(Long nodeMeasureId) {
        List<MeasurePotentialPlan> plans = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        List<Long> planIds = plans.stream().map(MeasurePotentialPlan::getId).toList();
        List<MeasurePotentialPlanDetail> details = planIds.isEmpty()
                ? Collections.emptyList()
                : measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(planIds);
        return toRow(PotentialRowType.PLAN, sumPlanDetails(details));

    }

    /** ACTFC 행: measure_potential_detail 전체 월별 합산 */
    private RealizationRowResponse buildActFcRow(Long nodeMeasureId) {
        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        List<Long> potentialIds = potentials.stream().map(MeasurePotential::getId).toList();
        List<MeasurePotentialDetail> details = potentialIds.isEmpty()
                ? Collections.emptyList()
                : measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(potentialIds);
        return toRow(PotentialRowType.ACTFC, sumDetails(details));
    }

    private RealizationRowResponse toRow(PotentialRowType type, BigDecimal[] monthly) {
        RealizationRowResponse row = new RealizationRowResponse();
        row.setType(type.getValue());
        row.setJan(str(monthly[0]));
        row.setFeb(str(monthly[1]));
        row.setMar(str(monthly[2]));
        row.setApr(str(monthly[3]));
        row.setMay(str(monthly[4]));
        row.setJun(str(monthly[5]));
        row.setJul(str(monthly[6]));
        row.setAug(str(monthly[7]));
        row.setSep(str(monthly[8]));
        row.setOct(str(monthly[9]));
        row.setNov(str(monthly[10]));
        row.setDec(str(monthly[11]));
        row.setYearTotal(str(sumArray(monthly)));
        return row;
    }

    /** measure_potential_plan_detail 목록 → 월별 합산 배열 [jan..dec] */
    private BigDecimal[] sumPlanDetails(List<MeasurePotentialPlanDetail> details) {
        BigDecimal[] m = new BigDecimal[12];
        for (int i = 0; i < 12; i++) m[i] = BigDecimal.ZERO;
        for (MeasurePotentialPlanDetail d : details) {
            m[0]  = m[0].add(nullToZero(d.getAmountJan()));
            m[1]  = m[1].add(nullToZero(d.getAmountFeb()));
            m[2]  = m[2].add(nullToZero(d.getAmountMar()));
            m[3]  = m[3].add(nullToZero(d.getAmountApr()));
            m[4]  = m[4].add(nullToZero(d.getAmountMay()));
            m[5]  = m[5].add(nullToZero(d.getAmountJun()));
            m[6]  = m[6].add(nullToZero(d.getAmountJul()));
            m[7]  = m[7].add(nullToZero(d.getAmountAug()));
            m[8]  = m[8].add(nullToZero(d.getAmountSep()));
            m[9]  = m[9].add(nullToZero(d.getAmountOct()));
            m[10] = m[10].add(nullToZero(d.getAmountNov()));
            m[11] = m[11].add(nullToZero(d.getAmountDec()));
        }
        return m;
    }

    /** measure_potential_detail 목록 → 월별 합산 배열 [jan..dec] */
    private BigDecimal[] sumDetails(List<MeasurePotentialDetail> details) {
        BigDecimal[] m = new BigDecimal[12];
        for (int i = 0; i < 12; i++) m[i] = BigDecimal.ZERO;
        for (MeasurePotentialDetail d : details) {
            m[0]  = m[0].add(nullToZero(d.getAmountJan()));
            m[1]  = m[1].add(nullToZero(d.getAmountFeb()));
            m[2]  = m[2].add(nullToZero(d.getAmountMar()));
            m[3]  = m[3].add(nullToZero(d.getAmountApr()));
            m[4]  = m[4].add(nullToZero(d.getAmountMay()));
            m[5]  = m[5].add(nullToZero(d.getAmountJun()));
            m[6]  = m[6].add(nullToZero(d.getAmountJul()));
            m[7]  = m[7].add(nullToZero(d.getAmountAug()));
            m[8]  = m[8].add(nullToZero(d.getAmountSep()));
            m[9]  = m[9].add(nullToZero(d.getAmountOct()));
            m[10] = m[10].add(nullToZero(d.getAmountNov()));
            m[11] = m[11].add(nullToZero(d.getAmountDec()));
        }
        return m;
    }

    private BigDecimal sumArray(BigDecimal[] m) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal v : m) sum = sum.add(v);
        return sum;
    }

    private BigDecimal nullToZero(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    private String str(BigDecimal v) {
        return v != null ? v.toPlainString() : null;
    }
}
