package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationAggregateRowResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationSectionResponse;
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
    void getRealization_calculatesSummaryAndRows() {
        NodeMeasure measure = new NodeMeasure();
        measure.setId(1L);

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
        assertThat(response.getCumulativeMonths()).isEqualTo(5);
        assertThat(response.getCumulativeProfitEffect()).isEqualTo("150");
        assertThat(response.getCurrency()).isEqualTo("KRW");
        assertThat(response.getRows()).hasSize(4);

        RealizationAggregateRowResponse planRow = response.getRows().get(0);
        RealizationAggregateRowResponse realizationRow = response.getRows().get(1);
        RealizationAggregateRowResponse gapRow = response.getRows().get(2);
        RealizationAggregateRowResponse rateAsGapRow = response.getRows().get(3);

        assertThat(planRow.getType()).isEqualTo("PLAN");
        assertThat(planRow.getYearTotal()).isEqualTo("300");
        assertThat(planRow.getJan()).isEqualTo("100");
        assertThat(planRow.getFeb()).isEqualTo("200");

        assertThat(realizationRow.getType()).isEqualTo("REALIZATION");
        assertThat(realizationRow.getYearTotal()).isEqualTo("150");
        assertThat(realizationRow.getJan()).isEqualTo("50");
        assertThat(realizationRow.getFeb()).isEqualTo("100");

        assertThat(gapRow.getType()).isEqualTo("GAP");
        assertThat(gapRow.getYearTotal()).isEqualTo("-150");
        assertThat(gapRow.getJan()).isEqualTo("-50");
        assertThat(gapRow.getFeb()).isEqualTo("-100");

        assertThat(rateAsGapRow.getType()).isEqualTo("GAP");
        assertThat(rateAsGapRow.getYearTotal()).isEqualTo("50%");
        assertThat(rateAsGapRow.getJan()).isEqualTo("50%");
        assertThat(rateAsGapRow.getFeb()).isEqualTo("50%");
        assertThat(rateAsGapRow.getMar()).isEqualTo("-");
    }
}
