package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.biz.freezing.persistence.port.FreezingPotentialQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionDetailItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.port.PotentialExecutionQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.domain.PotentialEditablePolicy;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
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
    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final FreezingPotentialQueryPort freezingPotentialQueryPort;

    @Override
    public PotentialExecutionSectionResponse getPotentials(Long nodeMeasureId) {
        NodeMeasure nodeMeasure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.INVALID_REQUEST,
                        "NodeMeasure not found: " + nodeMeasureId));

        FreezingPotential freezing = freezingPotentialQueryPort
                .findActiveByBusinessId(nodeMeasure.getNodeBusinessId())
                .orElse(null);

        List<PotentialExecutionItemResponse> planList = measurePotentialPlanQueryPort
                .findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .map(this::toResponseFromPlan)
                .toList();

        List<PotentialExecutionItemResponse> executionList = measurePotentialQueryPort
                .findActiveByNodeMeasureId(nodeMeasureId)
                .stream()
                .map(potential -> toResponse(potential, freezing))
                .toList();

        return PotentialExecutionSectionResponse.builder()
                .currency(nodeMeasure.getCurrencyCode())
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

    private PotentialExecutionItemResponse toResponse(MeasurePotential potential, FreezingPotential freezing) {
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
                        .isEditableJan(PotentialEditablePolicy.isEditable(d.getYear(), 1, freezing))
                        .isEditableFeb(PotentialEditablePolicy.isEditable(d.getYear(), 2, freezing))
                        .isEditableMar(PotentialEditablePolicy.isEditable(d.getYear(), 3, freezing))
                        .isEditableApr(PotentialEditablePolicy.isEditable(d.getYear(), 4, freezing))
                        .isEditableMay(PotentialEditablePolicy.isEditable(d.getYear(), 5, freezing))
                        .isEditableJun(PotentialEditablePolicy.isEditable(d.getYear(), 6, freezing))
                        .isEditableJul(PotentialEditablePolicy.isEditable(d.getYear(), 7, freezing))
                        .isEditableAug(PotentialEditablePolicy.isEditable(d.getYear(), 8, freezing))
                        .isEditableSep(PotentialEditablePolicy.isEditable(d.getYear(), 9, freezing))
                        .isEditableOct(PotentialEditablePolicy.isEditable(d.getYear(), 10, freezing))
                        .isEditableNov(PotentialEditablePolicy.isEditable(d.getYear(), 11, freezing))
                        .isEditableDec(PotentialEditablePolicy.isEditable(d.getYear(), 12, freezing))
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
