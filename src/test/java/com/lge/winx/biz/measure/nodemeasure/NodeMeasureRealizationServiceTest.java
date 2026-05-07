package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationAggregateRowResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationYearDetailResponse;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureRealizationService;
import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import com.lge.winx.common.enums.MeasureLevelCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureRealizationServiceTest {

    @Mock
    private NodeMeasureRepository nodeMeasureRepository;
    @Mock
    private MeasureTaskQueryPort measureTaskQueryPort;
    @Mock
    private MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    @Mock
    private MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    @Mock
    private MeasurePotentialQueryPort measurePotentialQueryPort;
    @Mock
    private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    @Mock
    private MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;

    @InjectMocks
    private NodeMeasureRealizationService nodeMeasureRealizationService;

    @Test
    void getRealization_singleYear_returnsRowsWithYearDetail() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(1L);
        measure.setCurrencyCode("KRW");

        MeasureTask t1 = new MeasureTask();
        t1.setStartDate(LocalDate.of(2026, 2, 10));
        t1.setEndDate(LocalDate.of(2026, 3, 5));
        MeasureTask t2 = new MeasureTask();
        t2.setStartDate(LocalDate.of(2026, 4, 1));
        t2.setEndDate(LocalDate.of(2026, 6, 1));

        MeasurePotentialPlan plan = new MeasurePotentialPlan();
        plan.setId(10L);
        MeasurePotentialPlanDetail planDetail = new MeasurePotentialPlanDetail();
        planDetail.setYear(2026);
        planDetail.setAmountJan(new BigDecimal("100"));
        planDetail.setAmountFeb(new BigDecimal("200"));

        MeasurePotential realization = new MeasurePotential();
        realization.setId(20L);
        MeasurePotentialDetail realizationDetail = new MeasurePotentialDetail();
        realizationDetail.setYear(2026);
        realizationDetail.setAmountJan(new BigDecimal("50"));
        realizationDetail.setAmountFeb(new BigDecimal("100"));

        when(nodeMeasureRepository.findById(1L)).thenReturn(Optional.of(measure));
        when(measureTaskQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(t1, t2));
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(plan));
        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(10L)).thenReturn(List.of(planDetail));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(realization));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(20L)).thenReturn(List.of(realizationDetail));
        when(measureApprovalHistoryQueryUseCase.getApprovalHistoryByMeasureAndLevel(
                1L, MeasureLevelCode.IL3.getCode(), "ko"
        )).thenReturn(List.of());

        RealizationSectionResponse response = nodeMeasureRealizationService.getRealization(1L, "ko");

        assertThat(response.getRealizationStartPoint()).isEqualTo("2026-02");
        assertThat(response.getCurrency()).isEqualTo("KRW");
        assertThat(response.getRows()).hasSize(4);

        RealizationAggregateRowResponse planRow = response.getRows().get(0);
        RealizationAggregateRowResponse realizationRow = response.getRows().get(1);
        RealizationAggregateRowResponse gapRow = response.getRows().get(2);
        RealizationAggregateRowResponse rateRow = response.getRows().get(3);

        assertThat(planRow.getType()).isEqualTo("PLAN");
        assertThat(planRow.getDetails()).hasSize(1);
        RealizationYearDetailResponse planDetail2026 = planRow.getDetails().get(0);
        assertThat(planDetail2026.getYear()).isEqualTo(2026);
        assertThat(planDetail2026.getYearTotal()).isEqualTo("300");
        assertThat(planDetail2026.getJan()).isEqualTo("100");
        assertThat(planDetail2026.getFeb()).isEqualTo("200");

        assertThat(realizationRow.getType()).isEqualTo("REALIZATION");
        assertThat(realizationRow.getDetails()).hasSize(1);
        RealizationYearDetailResponse realizationDetail2026 = realizationRow.getDetails().get(0);
        assertThat(realizationDetail2026.getYear()).isEqualTo(2026);
        assertThat(realizationDetail2026.getYearTotal()).isEqualTo("150");
        assertThat(realizationDetail2026.getJan()).isEqualTo("50");
        assertThat(realizationDetail2026.getFeb()).isEqualTo("100");

        assertThat(gapRow.getType()).isEqualTo("GAP");
        assertThat(gapRow.getDetails()).hasSize(1);
        RealizationYearDetailResponse gapDetail2026 = gapRow.getDetails().get(0);
        assertThat(gapDetail2026.getYear()).isEqualTo(2026);
        assertThat(gapDetail2026.getYearTotal()).isEqualTo("-150");
        assertThat(gapDetail2026.getJan()).isEqualTo("-50");
        assertThat(gapDetail2026.getFeb()).isEqualTo("-100");

        assertThat(rateRow.getType()).isEqualTo("ACHIEVEMENT_RATE");
        assertThat(rateRow.getDetails()).hasSize(1);
        RealizationYearDetailResponse rateDetail2026 = rateRow.getDetails().get(0);
        assertThat(rateDetail2026.getYear()).isEqualTo(2026);
        assertThat(rateDetail2026.getYearTotal()).isEqualTo("50%");
        assertThat(rateDetail2026.getJan()).isEqualTo("50%");
        assertThat(rateDetail2026.getFeb()).isEqualTo("50%");
        assertThat(rateDetail2026.getMar()).isEqualTo("-");
    }

    @Test
    void getRealization_multiYear_returnsDetailPerYear() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(2L);
        measure.setCurrencyCode("KRW");

        MeasurePotentialPlan plan = new MeasurePotentialPlan();
        plan.setId(10L);
        MeasurePotentialPlanDetail planDetail2025 = new MeasurePotentialPlanDetail();
        planDetail2025.setYear(2025);
        planDetail2025.setAmountJan(new BigDecimal("100"));
        MeasurePotentialPlanDetail planDetail2026 = new MeasurePotentialPlanDetail();
        planDetail2026.setYear(2026);
        planDetail2026.setAmountJan(new BigDecimal("200"));

        MeasurePotential realization = new MeasurePotential();
        realization.setId(20L);
        MeasurePotentialDetail realizationDetail2025 = new MeasurePotentialDetail();
        realizationDetail2025.setYear(2025);
        realizationDetail2025.setAmountJan(new BigDecimal("80"));
        MeasurePotentialDetail realizationDetail2026 = new MeasurePotentialDetail();
        realizationDetail2026.setYear(2026);
        realizationDetail2026.setAmountJan(new BigDecimal("160"));

        when(nodeMeasureRepository.findById(2L)).thenReturn(Optional.of(measure));
        when(measureTaskQueryPort.findActiveByNodeMeasureId(2L)).thenReturn(List.of());
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(2L)).thenReturn(List.of(plan));
        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(10L)).thenReturn(List.of(planDetail2025, planDetail2026));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(2L)).thenReturn(List.of(realization));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(20L)).thenReturn(List.of(realizationDetail2025, realizationDetail2026));
        when(measureApprovalHistoryQueryUseCase.getApprovalHistoryByMeasureAndLevel(
                2L, MeasureLevelCode.IL3.getCode(), "ko"
        )).thenReturn(List.of());

        RealizationSectionResponse response = nodeMeasureRealizationService.getRealization(2L, "ko");

        assertThat(response.getRows()).hasSize(4);

        RealizationAggregateRowResponse planRow = response.getRows().get(0);
        assertThat(planRow.getType()).isEqualTo("PLAN");
        assertThat(planRow.getDetails()).hasSize(2);
        assertThat(planRow.getDetails().get(0).getYear()).isEqualTo(2025);
        assertThat(planRow.getDetails().get(0).getJan()).isEqualTo("100");
        assertThat(planRow.getDetails().get(1).getYear()).isEqualTo(2026);
        assertThat(planRow.getDetails().get(1).getJan()).isEqualTo("200");
    }
}
