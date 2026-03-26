package com.lge.winx.biz.measure.nodemeasure;

import com.lge.winx.biz.measure.approval.application.port.MeasureApprovalHistoryQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionMonthlyAmountResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.ExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.RealizationRowResponse;
import com.lge.winx.biz.measure.nodemeasure.application.NodeMeasureExecutionService;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NodeMeasureExecutionServiceTest {

    @Mock private NodeMeasureQueryPort nodeMeasureQueryPort;
    @Mock private MeasureTaskQueryPort measureTaskQueryPort;
    @Mock private MeasurePotentialQueryPort measurePotentialQueryPort;
    @Mock private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    @Mock private MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    @Mock private MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;
    @Mock private MeasureApprovalHistoryQueryUseCase measureApprovalHistoryQueryUseCase;

    @InjectMocks
    private NodeMeasureExecutionService service;

    /**
     * financialEffects: Potential + PotentialDetail 기준으로 per-row 매핑 확인
     */
    @Test
    void getExecution_financialEffects_mapsPerPotentialAndDetail() {
        stubNodeMeasure(1L);
        stubNoTasks(1L);
        stubApprovalHistory(1L);

        MeasurePotential p = potential(10L, 1L, "AC0001", "매출", 1);
        MeasurePotentialDetail d = potentialDetail(100L, 10L, 2027,
                bd("1"), bd("11"), bd("2"), bd("3"), bd("1"), bd("23"),
                null, null, null, null, null, null);

        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(p));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L)).thenReturn(List.of(d));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L))).thenReturn(List.of(d));
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of());
//        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(List.of())).thenReturn(List.of());

        ExecutionSectionResponse response = service.getExecution(1L, "ko");

        assertThat(response.getFinancialEffects()).hasSize(1);
        RealizationRowResponse row = response.getFinancialEffects().get(0);
        assertThat(row.getId()).isEqualTo(10L);
        assertThat(row.getDetailId()).isEqualTo(100L);
        assertThat(row.getMeasureId()).isEqualTo(1L);
        assertThat(row.getAccountCode()).isEqualTo("AC0001");
        assertThat(row.getAccountName()).isEqualTo("매출");
        assertThat(row.getYear()).isEqualTo(2027);
        assertThat(row.getJan()).isEqualByComparingTo("1");
        assertThat(row.getFeb()).isEqualByComparingTo("11");
        assertThat(row.getMar()).isEqualByComparingTo("2");
        assertThat(row.getJun()).isEqualByComparingTo("23");
        assertThat(row.getJul()).isNull();
    }

    /**
     * operationIncome: AC0052 제외 후 Potential 월별 합산 (연도별)
     */
    @Test
    void getExecution_operationIncome_excludesAC0052_andAggregatesByYearMonth() {
        stubNodeMeasure(1L);
        stubNoTasks(1L);
        stubApprovalHistory(1L);

        MeasurePotential excluded = potential(20L, 1L, "AC0052", "기타KPIs", 2);
        MeasurePotentialDetail excludedDetail = potentialDetail(200L, 20L, 2027,
                bd("999"), null, null, null, null, null, null, null, null, null, null, null);

        MeasurePotential p1 = potential(10L, 1L, "AC0001", "매출", 1);
        MeasurePotentialDetail d1 = potentialDetail(100L, 10L, 2027,
                bd("10"), bd("20"), null, null, null, null, null, null, null, null, null, null);

        MeasurePotential p2 = potential(11L, 1L, "AC0002", "원가", 3);
        MeasurePotentialDetail d2 = potentialDetail(101L, 11L, 2027,
                bd("5"), bd("15"), null, null, null, null, null, null, null, null, null, null);

        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(excluded, p1, p2));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(20L)).thenReturn(List.of(excludedDetail));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L)).thenReturn(List.of(d1));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(11L)).thenReturn(List.of(d2));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L, 11L))).thenReturn(List.of(d1, d2));
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of());
//        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(List.of())).thenReturn(List.of());

        ExecutionSectionResponse response = service.getExecution(1L, "ko");

        assertThat(response.getOperationIncome()).hasSize(1);
        ExecutionMonthlyAmountResponse oi = response.getOperationIncome().get(0);
        assertThat(oi.getYear()).isEqualTo(2027);
        assertThat(oi.getJan()).isEqualByComparingTo("15");  // 10 + 5 (AC0052 999 제외)
        assertThat(oi.getFeb()).isEqualByComparingTo("35");  // 20 + 15
        assertThat(oi.getMar()).isEqualByComparingTo("0");
    }

    /**
     * gap: PotentialPlan 월별 합 - Potential 월별 합 (연도별)
     */
    @Test
    void getExecution_gap_isPlanMinusPotential_byYearMonth() {
        stubNodeMeasure(1L);
        stubNoTasks(1L);
        stubApprovalHistory(1L);

        MeasurePotential p = potential(10L, 1L, "AC0001", "매출", 1);
        MeasurePotentialDetail pd = potentialDetail(100L, 10L, 2027,
                bd("10"), bd("20"), null, null, null, null, null, null, null, null, null, null);

        MeasurePotentialPlan plan = plan(30L, 1L, "AC0001", "매출", 1);
        MeasurePotentialPlanDetail pld = planDetail(300L, 30L, 2027,
                bd("50"), bd("80"), null, null, null, null, null, null, null, null, null, null);

        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(p));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L)).thenReturn(List.of(pd));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L))).thenReturn(List.of(pd));
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(plan));
        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(List.of(30L))).thenReturn(List.of(pld));

        ExecutionSectionResponse response = service.getExecution(1L, "ko");

        assertThat(response.getGap()).hasSize(1);
        ExecutionMonthlyAmountResponse gap = response.getGap().get(0);
        assertThat(gap.getYear()).isEqualTo(2027);
        assertThat(gap.getJan()).isEqualByComparingTo("40");  // 50 - 10
        assertThat(gap.getFeb()).isEqualByComparingTo("60");  // 80 - 20
        assertThat(gap.getMar()).isEqualByComparingTo("0");
    }

    /**
     * gap: AC0052 plan은 제외되어야 함
     */
    @Test
    void getExecution_gap_excludesAC0052FromPlan() {
        stubNodeMeasure(1L);
        stubNoTasks(1L);
        stubApprovalHistory(1L);

        MeasurePotential p = potential(10L, 1L, "AC0001", "매출", 1);
        MeasurePotentialDetail pd = potentialDetail(100L, 10L, 2027,
                bd("10"), null, null, null, null, null, null, null, null, null, null, null);

        MeasurePotentialPlan excludedPlan = plan(31L, 1L, "AC0052", "기타KPIs", 2);
        MeasurePotentialPlan validPlan = plan(30L, 1L, "AC0001", "매출", 1);
        MeasurePotentialPlanDetail pld = planDetail(300L, 30L, 2027,
                bd("50"), null, null, null, null, null, null, null, null, null, null, null);

        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(p));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L)).thenReturn(List.of(pd));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L))).thenReturn(List.of(pd));
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(excludedPlan, validPlan));
        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(List.of(30L))).thenReturn(List.of(pld));

        ExecutionSectionResponse response = service.getExecution(1L, "ko");

        ExecutionMonthlyAmountResponse gap = response.getGap().get(0);
        assertThat(gap.getJan()).isEqualByComparingTo("40");  // 50 - 10 (AC0052 plan 제외)
    }

    /**
     * operationIncome / gap: 연도가 여러 개인 경우 연도별로 분리
     */
    @Test
    void getExecution_multipleYears_areReturnedSeparately() {
        stubNodeMeasure(1L);
        stubNoTasks(1L);
        stubApprovalHistory(1L);

        MeasurePotential p = potential(10L, 1L, "AC0001", "매출", 1);
        MeasurePotentialDetail d2026 = potentialDetail(100L, 10L, 2026,
                bd("100"), null, null, null, null, null, null, null, null, null, null, null);
        MeasurePotentialDetail d2027 = potentialDetail(101L, 10L, 2027,
                bd("200"), null, null, null, null, null, null, null, null, null, null, null);

        when(measurePotentialQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of(p));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(10L)).thenReturn(List.of(d2026, d2027));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(List.of(10L))).thenReturn(List.of(d2026, d2027));
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(1L)).thenReturn(List.of());
//        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(List.of())).thenReturn(List.of());

        ExecutionSectionResponse response = service.getExecution(1L, "ko");

        assertThat(response.getOperationIncome()).hasSize(2);
        assertThat(response.getOperationIncome())
                .extracting(ExecutionMonthlyAmountResponse::getYear)
                .containsExactly(2026, 2027);
        assertThat(response.getOperationIncome().get(0).getJan()).isEqualByComparingTo("100");
        assertThat(response.getOperationIncome().get(1).getJan()).isEqualByComparingTo("200");
    }

    // --- stub 헬퍼 ---

    private void stubNodeMeasure(Long id) {
        NodeMeasure m = new NodeMeasure();
        m.setId(id);
        when(nodeMeasureQueryPort.findById(id)).thenReturn(Optional.of(m));
    }

    private void stubNoTasks(Long measureId) {
        when(measureTaskQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
    }

    private void stubApprovalHistory(Long measureId) {
        when(measureApprovalHistoryQueryUseCase.getApprovalHistoryByMeasureAndLevel(
                measureId, MeasureLevelCode.IL2.getCode(), "ko")).thenReturn(List.of());
    }

    // --- 엔티티 헬퍼 ---

    private MeasurePotential potential(Long id, Long measureId, String accountCode, String accountName, Integer trackingId) {
        MeasurePotential p = new MeasurePotential();
        p.setId(id);
        p.setNodeMeasureId(measureId);
        p.setMeasureAccountCode(accountCode);
        p.setMeasureAccountName(accountName);
        p.setTrackingId(trackingId);
        return p;
    }

    private MeasurePotentialDetail potentialDetail(Long id, Long potentialId, Integer year,
            BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr, BigDecimal may, BigDecimal jun,
            BigDecimal jul, BigDecimal aug, BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {
        MeasurePotentialDetail d = new MeasurePotentialDetail();
        d.setId(id);
        d.setMeasurePotentialId(potentialId);
        d.setYear(year);
        d.setAmountJan(jan); d.setAmountFeb(feb); d.setAmountMar(mar);
        d.setAmountApr(apr); d.setAmountMay(may); d.setAmountJun(jun);
        d.setAmountJul(jul); d.setAmountAug(aug); d.setAmountSep(sep);
        d.setAmountOct(oct); d.setAmountNov(nov); d.setAmountDec(dec);
        return d;
    }

    private MeasurePotentialPlan plan(Long id, Long measureId, String accountCode, String accountName, Integer trackingId) {
        MeasurePotentialPlan p = new MeasurePotentialPlan();
        p.setId(id);
        p.setNodeMeasureId(measureId);
        p.setMeasureAccountCode(accountCode);
        p.setMeasureAccountName(accountName);
        p.setTrackingId(trackingId);
        return p;
    }

    private MeasurePotentialPlanDetail planDetail(Long id, Long planId, Integer year,
            BigDecimal jan, BigDecimal feb, BigDecimal mar, BigDecimal apr, BigDecimal may, BigDecimal jun,
            BigDecimal jul, BigDecimal aug, BigDecimal sep, BigDecimal oct, BigDecimal nov, BigDecimal dec) {
        MeasurePotentialPlanDetail d = new MeasurePotentialPlanDetail();
        d.setId(id);
        d.setMeasurePotentialPlanId(planId);
        d.setYear(year);
        d.setAmountJan(jan); d.setAmountFeb(feb); d.setAmountMar(mar);
        d.setAmountApr(apr); d.setAmountMay(may); d.setAmountJun(jun);
        d.setAmountJul(jul); d.setAmountAug(aug); d.setAmountSep(sep);
        d.setAmountOct(oct); d.setAmountNov(nov); d.setAmountDec(dec);
        return d;
    }

    private BigDecimal bd(String val) {
        return new BigDecimal(val);
    }
}
