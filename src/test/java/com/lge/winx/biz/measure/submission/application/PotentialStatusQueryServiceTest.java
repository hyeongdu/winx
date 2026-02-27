package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmissionPotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionPotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusItemResponse;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PotentialStatusQueryServiceTest {

    @InjectMocks
    private PotentialStatusQueryService potentialStatusQueryService;

    @Mock
    private MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;

    @Mock
    private MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;

    @Mock
    private MeasurePotentialQueryPort measurePotentialQueryPort;

    @Mock
    private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;

    @Mock
    private MeasureSubmissionQueryPort measureSubmissionQueryPort;

    @Mock
    private MeasureSubmissionPotentialQueryPort measureSubmissionPotentialQueryPort;

    // ── Fixture helpers ───────────────────────────────────────────────────────

    private MeasurePotentialPlan planWith(Long id) {
        MeasurePotentialPlan p = new MeasurePotentialPlan();
        p.setId(id);
        p.setNodeMeasureId(1L);
        p.setIsActive(true);
        return p;
    }

    private MeasurePotentialPlanDetail planDetailWith(Long planId,
            BigDecimal jan, BigDecimal feb) {
        MeasurePotentialPlanDetail d = new MeasurePotentialPlanDetail();
        d.setId(planId * 10);
        d.setMeasurePotentialPlanId(planId);
        d.setYear(2026);
        d.setAmountJan(jan);
        d.setAmountFeb(feb);
        return d;
    }

    private MeasurePotential potentialWith(Long id) {
        MeasurePotential p = new MeasurePotential();
        p.setId(id);
        p.setNodeMeasureId(1L);
        p.setIsActive(true);
        return p;
    }

    private MeasurePotentialDetail potentialDetailWith(Long potentialId,
            BigDecimal jan, BigDecimal feb) {
        MeasurePotentialDetail d = new MeasurePotentialDetail();
        d.setId(potentialId * 10);
        d.setMeasurePotentialId(potentialId);
        d.setYear(2026);
        d.setAmountJan(jan);
        d.setAmountFeb(feb);
        return d;
    }

    private MeasureSubmission submissionWith(Long id, int year, int month) {
        MeasureSubmission s = new MeasureSubmission();
        s.setId(id);
        s.setNodeMeasureId(1L);
        s.setYear(year);
        s.setMonth(month);
        return s;
    }

    private MeasureSubmissionPotential submissionPotentialWith(Long id, Long submissionId) {
        MeasureSubmissionPotential sp = new MeasureSubmissionPotential();
        sp.setId(id);
        sp.setMeasureSubmissionId(submissionId);
        return sp;
    }

    private MeasureSubmissionPotentialDetail submissionPotentialDetailWith(Long submissionPotentialId,
            BigDecimal jan, BigDecimal feb) {
        MeasureSubmissionPotentialDetail d = new MeasureSubmissionPotentialDetail();
        d.setId(submissionPotentialId * 10);
        d.setMeasureSubmissionPotentialId(submissionPotentialId);
        d.setAmountJan(jan);
        d.setAmountFeb(feb);
        return d;
    }

    // ── Tests ─────────────────────────────────────────────────────────────────

    @Test
    @DisplayName("5개 category(Plan, Act/FC, Previous Month, vs Plan, vs PM)가 순서대로 반환된다")
    void getPotentialStatus_returnsFiveCategories() {
        // given
        Long measureId = 1L;

        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        // when
        List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);

        // then
        assertThat(result).hasSize(5);
        assertThat(result.get(0).getCategory()).isEqualTo("Plan");
        assertThat(result.get(1).getCategory()).isEqualTo("Act/FC");
        assertThat(result.get(2).getCategory()).isEqualTo("Previous Month");
        assertThat(result.get(3).getCategory()).isEqualTo("vs Plan");
        assertThat(result.get(4).getCategory()).isEqualTo("vs PM");
    }

    @Test
    @DisplayName("Plan 행 - 월별 금액이 합산되어 반환된다")
    void getPotentialStatus_planRowSumsCorrectly() {
        // given
        Long measureId = 1L;
        MeasurePotentialPlan plan = planWith(100L);
        MeasurePotentialPlanDetail detail = planDetailWith(100L,
                BigDecimal.valueOf(100), BigDecimal.valueOf(200));

        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(plan));
        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(100L))
                .thenReturn(List.of(detail));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        // when
        List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
        PotentialStatusItemResponse plan_row = result.get(0);

        // then
        assertThat(plan_row.getCategory()).isEqualTo("Plan");
        assertThat(plan_row.getJan()).isEqualByComparingTo(BigDecimal.valueOf(100));
        assertThat(plan_row.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(200));
        assertThat(plan_row.getYearTotal()).isEqualByComparingTo(BigDecimal.valueOf(300));
    }

    @Test
    @DisplayName("Act/FC 행 - 월별 금액이 합산되어 반환된다")
    void getPotentialStatus_actFcRowSumsCorrectly() {
        // given
        Long measureId = 1L;
        MeasurePotential potential = potentialWith(200L);
        MeasurePotentialDetail detail = potentialDetailWith(200L,
                BigDecimal.valueOf(300), BigDecimal.valueOf(400));

        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(potential));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                .thenReturn(List.of(detail));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        // when
        List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
        PotentialStatusItemResponse actFcRow = result.get(1);

        // then
        assertThat(actFcRow.getCategory()).isEqualTo("Act/FC");
        assertThat(actFcRow.getJan()).isEqualByComparingTo(BigDecimal.valueOf(300));
        assertThat(actFcRow.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(400));
        assertThat(actFcRow.getYearTotal()).isEqualByComparingTo(BigDecimal.valueOf(700));
    }

    @Test
    @DisplayName("Previous Month 행 - 전월 제출 데이터가 합산되어 반환된다")
    void getPotentialStatus_previousMonthRowSumsCorrectly() {
        // given
        Long measureId = 1L;
        MeasureSubmission submission = submissionWith(300L, 2026, 1);
        MeasureSubmissionPotential sp = submissionPotentialWith(400L, 300L);
        MeasureSubmissionPotentialDetail spd = submissionPotentialDetailWith(400L,
                BigDecimal.valueOf(50), BigDecimal.valueOf(60));

        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                .thenReturn(Optional.of(submission));
        when(measureSubmissionPotentialQueryPort.findByMeasureSubmissionId(300L))
                .thenReturn(List.of(sp));
        when(measureSubmissionPotentialQueryPort.findDetailByMeasureSubmissionPotentialId(400L))
                .thenReturn(List.of(spd));

        // when
        List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
        PotentialStatusItemResponse pmRow = result.get(2);

        // then
        assertThat(pmRow.getCategory()).isEqualTo("Previous Month");
        assertThat(pmRow.getJan()).isEqualByComparingTo(BigDecimal.valueOf(50));
        assertThat(pmRow.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(60));
        assertThat(pmRow.getYearTotal()).isEqualByComparingTo(BigDecimal.valueOf(110));
    }

    @Test
    @DisplayName("Previous Month 행 - 전월 제출 데이터 없으면 모두 0 반환")
    void getPotentialStatus_previousMonthRow_returnsZeroWhenNoSubmission() {
        // given
        Long measureId = 1L;
        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        // when
        List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
        PotentialStatusItemResponse pmRow = result.get(2);

        // then
        assertThat(pmRow.getCategory()).isEqualTo("Previous Month");
        assertThat(pmRow.getJan()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(pmRow.getYearTotal()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("vs Plan 행 = Act/FC - Plan 월별 차이가 정확히 계산된다")
    void getPotentialStatus_vsPlanRowCalculatesCorrectly() {
        // given: Plan jan=100, Act/FC jan=300 → vs Plan jan=200
        Long measureId = 1L;

        MeasurePotentialPlan plan = planWith(100L);
        MeasurePotentialPlanDetail planDetail = planDetailWith(100L,
                BigDecimal.valueOf(100), BigDecimal.valueOf(200));

        MeasurePotential potential = potentialWith(200L);
        MeasurePotentialDetail potentialDetail = potentialDetailWith(200L,
                BigDecimal.valueOf(300), BigDecimal.valueOf(500));

        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(plan));
        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(100L))
                .thenReturn(List.of(planDetail));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(potential));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                .thenReturn(List.of(potentialDetail));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        // when
        List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
        PotentialStatusItemResponse vsPlanRow = result.get(3);

        // then: Act/FC(300) - Plan(100) = 200
        assertThat(vsPlanRow.getCategory()).isEqualTo("vs Plan");
        assertThat(vsPlanRow.getJan()).isEqualByComparingTo(BigDecimal.valueOf(200)); // 300-100
        assertThat(vsPlanRow.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(300)); // 500-200
    }

    @Test
    @DisplayName("vs PM 행 = Act/FC - Previous Month 월별 차이가 정확히 계산된다")
    void getPotentialStatus_vsPmRowCalculatesCorrectly() {
        // given: Act/FC jan=300, PM jan=50 → vs PM jan=250
        Long measureId = 1L;

        MeasurePotential potential = potentialWith(200L);
        MeasurePotentialDetail potentialDetail = potentialDetailWith(200L,
                BigDecimal.valueOf(300), BigDecimal.valueOf(400));

        MeasureSubmission submission = submissionWith(300L, 2026, 1);
        MeasureSubmissionPotential sp = submissionPotentialWith(400L, 300L);
        MeasureSubmissionPotentialDetail spd = submissionPotentialDetailWith(400L,
                BigDecimal.valueOf(50), BigDecimal.valueOf(100));

        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(potential));
        when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                .thenReturn(List.of(potentialDetail));
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                .thenReturn(Optional.of(submission));
        when(measureSubmissionPotentialQueryPort.findByMeasureSubmissionId(300L))
                .thenReturn(List.of(sp));
        when(measureSubmissionPotentialQueryPort.findDetailByMeasureSubmissionPotentialId(400L))
                .thenReturn(List.of(spd));

        // when
        List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
        PotentialStatusItemResponse vsPmRow = result.get(4);

        // then: Act/FC(300) - PM(50) = 250
        assertThat(vsPmRow.getCategory()).isEqualTo("vs PM");
        assertThat(vsPmRow.getJan()).isEqualByComparingTo(BigDecimal.valueOf(250)); // 300-50
        assertThat(vsPmRow.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(300)); // 400-100
    }

    @Test
    @DisplayName("null 금액 필드는 0으로 처리되어 NullPointerException이 발생하지 않는다")
    void getPotentialStatus_handlesNullAmountsGracefully() {
        // given
        Long measureId = 1L;
        MeasurePotentialPlan plan = planWith(100L);
        MeasurePotentialPlanDetail detailWithNulls = new MeasurePotentialPlanDetail();
        detailWithNulls.setId(1000L);
        detailWithNulls.setMeasurePotentialPlanId(100L);
        // 모든 amount 필드가 null

        when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId))
                .thenReturn(List.of(plan));
        when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(100L))
                .thenReturn(List.of(detailWithNulls));
        when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
        when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                .thenReturn(Optional.empty());

        // when & then: NPE 없이 정상 수행
        List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);

        assertThat(result).hasSize(5);
        assertThat(result.get(0).getJan()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(result.get(0).getYearTotal()).isEqualByComparingTo(BigDecimal.ZERO);
    }
}
