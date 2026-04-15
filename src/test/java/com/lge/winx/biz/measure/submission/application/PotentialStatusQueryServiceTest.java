package com.lge.winx.biz.measure.submission.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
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
import com.lge.winx.biz.measure.submission.api.dto.response.PotentialStatusDetailResponse;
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

        private MeasurePotentialPlanDetail planDetailWith(Long planId, Integer year, BigDecimal jan, BigDecimal feb) {
                MeasurePotentialPlanDetail d = new MeasurePotentialPlanDetail();
                d.setId(planId * 10);
                d.setMeasurePotentialPlanId(planId);
                d.setYear(year);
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

        private MeasurePotentialDetail potentialDetailWith(Long potentialId, Integer year, BigDecimal jan,
                        BigDecimal feb) {
                MeasurePotentialDetail d = new MeasurePotentialDetail();
                d.setId(potentialId * 10);
                d.setMeasurePotentialId(potentialId);
                d.setYear(year);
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

        private MeasureSubmissionPotentialDetail submissionPotentialDetailWith(Long spId, BigDecimal jan,
                        BigDecimal feb) {
                MeasureSubmissionPotentialDetail d = new MeasureSubmissionPotentialDetail();
                d.setId(spId * 10);
                d.setMeasureSubmissionPotentialId(spId);
                d.setAmountJan(jan);
                d.setAmountFeb(feb);
                return d;
        }

        // details 리스트의 첫 번째 항목 추출 헬퍼
        private PotentialStatusDetailResponse detail(PotentialStatusItemResponse row) {
                return row.getDetails().get(0);
        }

        // ── Tests ─────────────────────────────────────────────────────────────────

        @Test
        @DisplayName("5개 category(Plan, Act/FC, Previous Month, vs Plan, vs PM)가 순서대로 반환된다")
        void getPotentialStatus_returnsFiveCategories() {
                Long measureId = 1L;

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);

                assertThat(result).hasSize(5);
                assertThat(result.get(0).getCategory()).isEqualTo("Plan");
                assertThat(result.get(1).getCategory()).isEqualTo("Act/FC");
                assertThat(result.get(2).getCategory()).isEqualTo("Previous Month");
                assertThat(result.get(3).getCategory()).isEqualTo("vs Plan");
                assertThat(result.get(4).getCategory()).isEqualTo("vs PM");
        }

        @Test
        @DisplayName("데이터가 없으면 details는 빈 리스트로 반환된다")
        void getPotentialStatus_emptyData_returnsEmptyDetails() {
                Long measureId = 1L;

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);

                // 데이터가 없으면 details가 비어 있음
                result.forEach(row -> assertThat(row.getDetails()).isNotNull().isEmpty());
        }

        @Test
        @DisplayName("Plan 행 - bulk 조회 후 year별 합산이 details로 반환된다")
        void getPotentialStatus_planRowSumsCorrectly() {
                Long measureId = 1L;
                MeasurePotentialPlan plan = planWith(100L);
                MeasurePotentialPlanDetail d = planDetailWith(100L, 2026, BigDecimal.valueOf(100),
                                BigDecimal.valueOf(200));

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(plan));
                // 핵심: Service가 findByMeasurePotentialPlanIdIn (bulk) 호출
                when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(anyList()))
                                .thenReturn(List.of(d));
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusDetailResponse planDetail = detail(result.get(0));

                assertThat(result.get(0).getCategory()).isEqualTo("Plan");
                assertThat(planDetail.getYear()).isEqualTo(2026);
                assertThat(planDetail.getJan()).isEqualByComparingTo(BigDecimal.valueOf(100));
                assertThat(planDetail.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(200));
                assertThat(planDetail.getYearTotal()).isEqualByComparingTo(BigDecimal.valueOf(300));
        }

        @Test
        @DisplayName("Plan 행 - 동일 year 여러 planDetail은 합산된다")
        void getPotentialStatus_planRow_sameYearDetailsSummed() {
                Long measureId = 1L;
                MeasurePotentialPlan plan1 = planWith(100L);
                MeasurePotentialPlan plan2 = planWith(101L);
                // 두 plan 모두 2026년 → 합산되어 detail 1개
                MeasurePotentialPlanDetail d1 = planDetailWith(100L, 2026, BigDecimal.valueOf(100),
                                BigDecimal.valueOf(200));
                MeasurePotentialPlanDetail d2 = planDetailWith(101L, 2026, BigDecimal.valueOf(50),
                                BigDecimal.valueOf(80));

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId))
                                .thenReturn(List.of(plan1, plan2));
                when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(anyList()))
                                .thenReturn(List.of(d1, d2));
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusItemResponse planRow = result.get(0);

                // 동일 year → details 1개로 합산
                assertThat(planRow.getDetails()).hasSize(1);
                assertThat(detail(planRow).getYear()).isEqualTo(2026);
                assertThat(detail(planRow).getJan()).isEqualByComparingTo(BigDecimal.valueOf(150)); // 100+50
                assertThat(detail(planRow).getFeb()).isEqualByComparingTo(BigDecimal.valueOf(280)); // 200+80
        }

        @Test
        @DisplayName("Plan 행 - 다른 year는 별개의 detail로 반환된다")
        void getPotentialStatus_planRow_differentYearsSeparateDetails() {
                Long measureId = 1L;
                MeasurePotentialPlan plan = planWith(100L);
                MeasurePotentialPlanDetail d2025 = planDetailWith(100L, 2025, BigDecimal.valueOf(50), BigDecimal.ZERO);
                MeasurePotentialPlanDetail d2026 = planDetailWith(101L, 2026, BigDecimal.valueOf(100), BigDecimal.ZERO);

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(plan));
                when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(anyList()))
                                .thenReturn(List.of(d2025, d2026));
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusItemResponse planRow = result.get(0);

                // 다른 year → details 2개
                assertThat(planRow.getDetails()).hasSize(2);
        }

        @Test
        @DisplayName("Act/FC 행 - bulk 조회 후 year별 합산이 details로 반환된다")
        void getPotentialStatus_actFcRowSumsCorrectly() {
                Long measureId = 1L;
                MeasurePotential potential = potentialWith(200L);
                MeasurePotentialDetail d = potentialDetailWith(200L, 2026, BigDecimal.valueOf(300),
                                BigDecimal.valueOf(400));

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
                // 핵심: Service가 findByMeasurePotentialIdIn (bulk) 호출
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList())).thenReturn(List.of(d));
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusDetailResponse actFcDetail = detail(result.get(1));

                assertThat(result.get(1).getCategory()).isEqualTo("Act/FC");
                assertThat(actFcDetail.getJan()).isEqualByComparingTo(BigDecimal.valueOf(300));
                assertThat(actFcDetail.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(400));
                assertThat(actFcDetail.getYearTotal()).isEqualByComparingTo(BigDecimal.valueOf(700));
        }

        @Test
        @DisplayName("Previous Month 행 - 전월 제출 데이터가 합산되어 반환된다")
        void getPotentialStatus_previousMonthRowSumsCorrectly() {
                Long measureId = 1L;
                MeasureSubmission submission = submissionWith(300L, 2026, 1);
                MeasureSubmissionPotential sp = submissionPotentialWith(400L, 300L);
                MeasureSubmissionPotentialDetail spd = submissionPotentialDetailWith(400L,
                                BigDecimal.valueOf(50), BigDecimal.valueOf(60));

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.of(submission));
                when(measureSubmissionPotentialQueryPort.findByMeasureSubmissionId(300L)).thenReturn(List.of(sp));
                when(measureSubmissionPotentialQueryPort.findDetailByMeasureSubmissionPotentialId(400L))
                                .thenReturn(List.of(spd));

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusDetailResponse pmDetail = detail(result.get(2));

                assertThat(result.get(2).getCategory()).isEqualTo("Previous Month");
                assertThat(pmDetail.getJan()).isEqualByComparingTo(BigDecimal.valueOf(50));
                assertThat(pmDetail.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(60));
                assertThat(pmDetail.getYearTotal()).isEqualByComparingTo(BigDecimal.valueOf(110));
        }

        @Test
        @DisplayName("Previous Month 행 - 제출 데이터 없으면 details 빈 리스트 반환")
        void getPotentialStatus_previousMonthRow_returnsEmptyWhenNoSubmission() {
                Long measureId = 1L;
                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);

                // 제출 없으면 PM details 비어있음
                assertThat(result.get(2).getCategory()).isEqualTo("Previous Month");
                assertThat(result.get(2).getDetails()).isEmpty();
        }

        @Test
        @DisplayName("vs Plan 행 = Act/FC - Plan 월별 차이가 정확히 계산된다")
        void getPotentialStatus_vsPlanRowCalculatesCorrectly() {
                Long measureId = 1L;

                MeasurePotentialPlan plan = planWith(100L);
                MeasurePotentialPlanDetail planDetail = planDetailWith(100L, 2026, BigDecimal.valueOf(100),
                                BigDecimal.valueOf(200));
                MeasurePotential potential = potentialWith(200L);
                MeasurePotentialDetail potentialDetail = potentialDetailWith(200L, 2026, BigDecimal.valueOf(300),
                                BigDecimal.valueOf(500));

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(plan));
                when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(anyList()))
                                .thenReturn(List.of(planDetail));
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                                .thenReturn(List.of(potentialDetail));
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusDetailResponse vsPlanDetail = detail(result.get(3));

                assertThat(result.get(3).getCategory()).isEqualTo("vs Plan");
                assertThat(vsPlanDetail.getJan()).isEqualByComparingTo(BigDecimal.valueOf(200)); // 300-100
                assertThat(vsPlanDetail.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(300)); // 500-200
        }

        @Test
        @DisplayName("vs PM 행 = Act/FC - Previous Month 월별 차이가 정확히 계산된다")
        void getPotentialStatus_vsPmRowCalculatesCorrectly() {
                Long measureId = 1L;

                MeasurePotential potential = potentialWith(200L);
                MeasurePotentialDetail potentialDetail = potentialDetailWith(200L, 2026, BigDecimal.valueOf(300),
                                BigDecimal.valueOf(400));
                MeasureSubmission submission = submissionWith(300L, 2026, 1);
                MeasureSubmissionPotential sp = submissionPotentialWith(400L, 300L);
                MeasureSubmissionPotentialDetail spd = submissionPotentialDetailWith(400L,
                                BigDecimal.valueOf(50), BigDecimal.valueOf(100));

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                                .thenReturn(List.of(potentialDetail));
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.of(submission));
                when(measureSubmissionPotentialQueryPort.findByMeasureSubmissionId(300L)).thenReturn(List.of(sp));
                when(measureSubmissionPotentialQueryPort.findDetailByMeasureSubmissionPotentialId(400L))
                                .thenReturn(List.of(spd));

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusDetailResponse vsPmDetail = detail(result.get(4));

                assertThat(result.get(4).getCategory()).isEqualTo("vs PM");
                assertThat(vsPmDetail.getJan()).isEqualByComparingTo(BigDecimal.valueOf(250)); // 300-50
                assertThat(vsPmDetail.getFeb()).isEqualByComparingTo(BigDecimal.valueOf(300)); // 400-100
        }

        @Test
        @DisplayName("null 금액 필드는 0으로 처리되어 NullPointerException이 발생하지 않는다")
        void getPotentialStatus_handlesNullAmountsGracefully() {
                Long measureId = 1L;
                MeasurePotentialPlan plan = planWith(100L);
                MeasurePotentialPlanDetail detailWithNulls = new MeasurePotentialPlanDetail();
                detailWithNulls.setId(1000L);
                detailWithNulls.setMeasurePotentialPlanId(100L);
                detailWithNulls.setYear(2026);
                // 모든 amount 필드 null

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(plan));
                when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(anyList()))
                                .thenReturn(List.of(detailWithNulls));
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);

                assertThat(result).hasSize(5);
                assertThat(detail(result.get(0)).getJan()).isEqualByComparingTo(BigDecimal.ZERO);
                assertThat(detail(result.get(0)).getYearTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("Plan 행 - AC0000 accountCode인 Plan은 집계에서 제외된다")
        void getPotentialStatus_planRow_excludesAC0000() {
                Long measureId = 1L;

                // plan1: 일반 코드 → 포함
                MeasurePotentialPlan plan1 = planWith(100L);
                plan1.setMeasureAccountCode("AC0001");

                // plan2: AC0000 → 제외
                MeasurePotentialPlan plan2 = planWith(101L);
                plan2.setMeasureAccountCode("AC0000");

                MeasurePotentialPlanDetail d1 = planDetailWith(100L, 2026, BigDecimal.valueOf(200), BigDecimal.ZERO);

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId))
                                .thenReturn(List.of(plan1, plan2));
                // AC0000인 plan2는 ID 목록에서 제외되므로 findByMeasurePotentialPlanIdIn은
                // plan1의 ID(100L)만 포함한 리스트로 호출됨 → d1만 반환
                when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanIdIn(anyList()))
                                .thenReturn(List.of(d1));
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusDetailResponse planDetail = detail(result.get(0));

                // AC0000 plan2의 금액은 집계에 포함되지 않음
                assertThat(planDetail.getJan()).isEqualByComparingTo(BigDecimal.valueOf(200));
        }

        @Test
        @DisplayName("vs PM 행 - Previous Month 실데이터 없으면 Act/FC 값 대신 0으로 채워진다")
        void getPotentialStatus_vsPmRow_returnsZerosWhenNoPreviousMonthData() {
                Long measureId = 1L;

                // Act/FC에 데이터 있음 (jan=300)
                MeasurePotential potential = potentialWith(200L);
                MeasurePotentialDetail potentialDetail = potentialDetailWith(200L, 2026,
                                BigDecimal.valueOf(300), BigDecimal.ZERO);

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                                .thenReturn(List.of(potentialDetail));
                // PM 제출 데이터 없음
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusItemResponse vsPmRow = result.get(4);

                assertThat(vsPmRow.getCategory()).isEqualTo("vs PM");
                // PM 실데이터 없으면 Act/FC 값(300)이 그대로 오지 않고 0으로 채워져야 함
                assertThat(vsPmRow.getDetails()).hasSize(1);
                assertThat(detail(vsPmRow).getJan()).isEqualByComparingTo(BigDecimal.ZERO);
                assertThat(detail(vsPmRow).getYearTotal()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("vs PM 행 - Previous Month 실데이터 있으면 Act/FC - PM 차이로 계산된다 (기존 동작 유지)")
        void getPotentialStatus_vsPmRow_calculatesDiffWhenPreviousMonthDataExists() {
                Long measureId = 1L;

                // Act/FC jan=300, PM jan=50 → vs PM jan=250
                MeasurePotential potential = potentialWith(200L);
                MeasurePotentialDetail potentialDetail = potentialDetailWith(200L, 2026,
                                BigDecimal.valueOf(300), BigDecimal.ZERO);
                MeasureSubmission submission = submissionWith(300L, 2026, 1);
                MeasureSubmissionPotential sp = submissionPotentialWith(400L, 300L);
                MeasureSubmissionPotentialDetail spd = submissionPotentialDetailWith(400L,
                                BigDecimal.valueOf(50), BigDecimal.ZERO);

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                                .thenReturn(List.of(potentialDetail));
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.of(submission));
                when(measureSubmissionPotentialQueryPort.findByMeasureSubmissionId(300L)).thenReturn(List.of(sp));
                when(measureSubmissionPotentialQueryPort.findDetailByMeasureSubmissionPotentialId(400L))
                                .thenReturn(List.of(spd));

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusItemResponse vsPmRow = result.get(4);

                assertThat(vsPmRow.getCategory()).isEqualTo("vs PM");
                assertThat(detail(vsPmRow).getJan()).isEqualByComparingTo(BigDecimal.valueOf(250)); // 300-50
        }

        @Test
        @DisplayName("Act/FC 행 - AC0000 accountCode인 Potential은 집계에서 제외된다")
        void getPotentialStatus_actFcRow_excludesAC0000() {
                Long measureId = 1L;

                // potential1: 일반 코드 → 포함
                MeasurePotential potential1 = potentialWith(200L);
                potential1.setMeasureAccountCode("AC0002");

                // potential2: AC0000 → 제외
                MeasurePotential potential2 = potentialWith(201L);
                potential2.setMeasureAccountCode("AC0000");

                MeasurePotentialDetail d1 = potentialDetailWith(200L, 2026, BigDecimal.valueOf(500), BigDecimal.ZERO);

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(measureId)).thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(measureId))
                                .thenReturn(List.of(potential1, potential2));
                // AC0000인 potential2는 제외되므로 potential1의 ID(200L)만으로 bulk 조회
                when(measurePotentialDetailQueryPort.findByMeasurePotentialIdIn(anyList()))
                                .thenReturn(List.of(d1));
                when(measureSubmissionQueryPort.findByNodeMeasureIdAndYearAndMonth(anyLong(), anyInt(), anyInt()))
                                .thenReturn(Optional.empty());

                List<PotentialStatusItemResponse> result = potentialStatusQueryService.getPotentialStatus(measureId);
                PotentialStatusDetailResponse actFcDetail = detail(result.get(1));

                // AC0000 potential2의 금액은 집계에 포함되지 않음
                assertThat(actFcDetail.getJan()).isEqualByComparingTo(BigDecimal.valueOf(500));
        }
}
