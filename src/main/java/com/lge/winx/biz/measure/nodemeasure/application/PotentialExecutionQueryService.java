package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionDetailItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.common.api.dto.ComCodeResponse;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PotentialExecutionQueryService implements PotentialExecutionQueryUseCase {

    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;

    @Override
    public PotentialExecutionSectionResponse getPotentials(Long nodeMeasureId) {

        List<PotentialExecutionItemResponse> planList = measurePotentialPlanQueryPort
                .findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .map(this::toResponseFromPlan)
                .toList();

        List<PotentialExecutionItemResponse> executionList = measurePotentialQueryPort
                .findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .map(this::toResponse)
                .toList();

        return PotentialExecutionSectionResponse.builder()
                .planList(planList)
                .executionList(executionList)
                .build();
    }

    private PotentialExecutionItemResponse toResponseFromPlan(MeasurePotentialPlan plan) {
        List<MeasurePotentialPlanDetail> detailList = measurePotentialPlanDetailQueryPort
                .findByMeasurePotentialPlanId(plan.getId());

        List<PotentialExecutionDetailItemResponse> detailResponses = detailList.stream()
                .map(d -> PotentialExecutionDetailItemResponse.builder()
                        .id(d.getId())
                        .year(d.getYear())
                        .amountJan(d.getAmountJan())
                        .amountFeb(d.getAmountFeb())
                        .amountMar(d.getAmountMar())
                        .amountApr(d.getAmountApr())
                        .amountMay(d.getAmountMay())
                        .amountJun(d.getAmountJun())
                        .amountJul(d.getAmountJul())
                        .amountAug(d.getAmountAug())
                        .amountSep(d.getAmountSep())
                        .amountOct(d.getAmountOct())
                        .amountNov(d.getAmountNov())
                        .amountDec(d.getAmountDec())
                        .totalAmount(d.getTotalAmount())
                        .isEditableJan(false)
                        .isEditableFeb(false)
                        .isEditableMar(false)
                        .isEditableApr(false)
                        .isEditableMay(false)
                        .isEditableJun(false)
                        .isEditableJul(false)
                        .isEditableAug(false)
                        .isEditableSep(false)
                        .isEditableOct(false)
                        .isEditableNov(false)
                        .isEditableDec(false)
                        .isEditableTotalAmount(false)
                        .build())
                .toList();

        return PotentialExecutionItemResponse.builder()
                .id(plan.getId())
                .measureAccountCode(plan.getMeasureAccountCode())
                .measureAccountName(plan.getMeasureAccountName())
                .trackingId(plan.getTrackingId())
                .details(detailResponses)
                .build();
    }

    private PotentialExecutionItemResponse toResponse(MeasurePotential potential) {
        List<MeasurePotentialDetail> detailList = measurePotentialDetailQueryPort
                .findByMeasurePotentialId(potential.getId());

        List<PotentialExecutionDetailItemResponse> detailResponses = detailList.stream()
                .map(d -> PotentialExecutionDetailItemResponse.builder()
                        .id(d.getId())
                        .year(d.getYear())
                        .amountJan(d.getAmountJan())
                        .amountFeb(d.getAmountFeb())
                        .amountMar(d.getAmountMar())
                        .amountApr(d.getAmountApr())
                        .amountMay(d.getAmountMay())
                        .amountJun(d.getAmountJun())
                        .amountJul(d.getAmountJul())
                        .amountAug(d.getAmountAug())
                        .amountSep(d.getAmountSep())
                        .amountOct(d.getAmountOct())
                        .amountNov(d.getAmountNov())
                        .amountDec(d.getAmountDec())
                        .totalAmount(d.getTotalAmount())
                        .isEditableJan(true)
                        .isEditableFeb(true)
                        .isEditableMar(true)
                        .isEditableApr(true)
                        .isEditableMay(true)
                        .isEditableJun(true)
                        .isEditableJul(true)
                        .isEditableAug(true)
                        .isEditableSep(true)
                        .isEditableOct(true)
                        .isEditableNov(true)
                        .isEditableDec(true)
                        .isEditableTotalAmount(false)
                        .build())
                .toList();

        return PotentialExecutionItemResponse.builder()
                .id(potential.getId())
                .measureAccountCode(potential.getMeasureAccountCode())
                .measureAccountName(potential.getMeasureAccountName())
                .trackingId(potential.getTrackingId())
                .details(detailResponses)
                .build();
    }
}
