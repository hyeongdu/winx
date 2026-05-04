package com.lge.winx.biz.measure.nodemeasure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.freezing.persistence.entity.FreezingPotential;
import com.lge.winx.biz.freezing.persistence.port.FreezingPotentialQueryPort;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionDetailItemResponse;
import com.lge.winx.biz.measure.nodemeasure.api.dto.response.PotentialExecutionSectionResponse;
import com.lge.winx.biz.measure.nodemeasure.application.PotentialExecutionQueryService;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureSecurityContentAccessEnsureUseCase;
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
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.exception.CustomApiException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PotentialExecutionQueryServiceTest {

        @InjectMocks
        private PotentialExecutionQueryService potentialExecutionQueryService;

        @Mock
        private MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;

        @Mock
        private MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;

        @Mock
        private MeasurePotentialQueryPort measurePotentialQueryPort;

        @Mock
        private MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;

        @Mock
        private NodeMeasureQueryPort nodeMeasureQueryPort;

        @Mock
        private FreezingPotentialQueryPort freezingPotentialQueryPort;

        @Mock
        private MeasureSecurityContentAccessEnsureUseCase measureSecurityContentAccessEnsureUseCase;

        private MockedStatic<AppClock> appClockMock;

        // 테스트 기준 날짜: 2026-03-12
        private static final LocalDate FAKE_TODAY = LocalDate.of(2026, 3, 12);
        private static final Long NODE_MEASURE_ID = 10L;
        private static final Long BUSINESS_ID = 1L;

        @BeforeEach
        void setUp() {
                appClockMock = mockStatic(AppClock.class);
                appClockMock.when(AppClock::today).thenReturn(FAKE_TODAY);

                NodeMeasure nodeMeasure = new NodeMeasure();
                nodeMeasure.setId(NODE_MEASURE_ID);
                nodeMeasure.setNodeBusinessId(BUSINESS_ID);
                when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.of(nodeMeasure));
                doNothing()
                                .when(measureSecurityContentAccessEnsureUseCase)
                                .ensureCurrentUserMayViewMeasureData(anyLong(), anyLong());
        }

        @AfterEach
        void tearDown() {
                appClockMock.close();
        }

        // ── Fixture helpers ───────────────────────────────────────────────────────

        private MeasurePotentialDetail detailOf(Long id, int year) {
                MeasurePotentialDetail d = new MeasurePotentialDetail();
                d.setId(id);
                d.setYear(year);
                d.setAmountJan(BigDecimal.valueOf(100));
                d.setAmountMar(BigDecimal.valueOf(300));
                return d;
        }

        private FreezingPotential freezingOf(int year, int month) {
                FreezingPotential f = new FreezingPotential();
                f.setYear(year);
                f.setMonth(month);
                f.setIsActive(true);
                return f;
        }

        // ── Plan 관련 테스트 ────────────────────────────────────────────────────────

        @Test
        @DisplayName("Plan의 isEditable은 FreezingPotential 여부와 무관하게 항상 false다")
        void planIsEditable_alwaysFalse() {
                // given
                MeasurePotentialPlan plan = new MeasurePotentialPlan();
                plan.setId(100L);
                plan.setTrackingId(1);
                plan.setMeasureAccountCode("ACC_01");
                plan.setMeasureAccountName("Account 1");

                MeasurePotentialPlanDetail planDetail = new MeasurePotentialPlanDetail();
                planDetail.setId(1000L);
                planDetail.setYear(2026);

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of(plan));
                when(measurePotentialPlanDetailQueryPort.findByMeasurePotentialPlanId(100L))
                                .thenReturn(List.of(planDetail));
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of());
                when(freezingPotentialQueryPort.findActiveByBusinessId(BUSINESS_ID))
                                .thenReturn(Optional.empty());

                // when
                PotentialExecutionSectionResponse response = potentialExecutionQueryService
                                .getPotentials(NODE_MEASURE_ID, "ko");

                // then
                var detail = response.getPlanList().get(0).getDetails().get(0);
                assertThat(detail.isEditableJan()).isFalse();
                assertThat(detail.isEditableFeb()).isFalse();
                assertThat(detail.isEditableMar()).isFalse();
                assertThat(detail.isEditableApr()).isFalse();
                assertThat(detail.isEditableMay()).isFalse();
                assertThat(detail.isEditableJun()).isFalse();
                assertThat(detail.isEditableJul()).isFalse();
                assertThat(detail.isEditableAug()).isFalse();
                assertThat(detail.isEditableSep()).isFalse();
                assertThat(detail.isEditableOct()).isFalse();
                assertThat(detail.isEditableNov()).isFalse();
                assertThat(detail.isEditableDec()).isFalse();
        }

        // ── 기본 룰 (FreezingPotential 없을 때) ────────────────────────────────────

        @Test
        @DisplayName("FreezingPotential 없을 때 현재 연월(2026-03)과 일치하는 셀만 수정 가능하다")
        void noFreezing_onlyCurrentYearMonthIsEditable() {
                // given - FAKE_TODAY = 2026-03-12, 현재 연월 = 2026/3
                MeasurePotential potential = potentialOf(200L, 2);
                MeasurePotentialDetail detail = detailOf(2000L, 2026);

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                                .thenReturn(List.of(detail));
                when(freezingPotentialQueryPort.findActiveByBusinessId(BUSINESS_ID))
                                .thenReturn(Optional.empty());

                // when
                var detailResponse = getPotentialDetail();

                // then - 3월(현재)만 true, 나머지 false
                assertThat(detailResponse.isEditableJan()).isFalse();
                assertThat(detailResponse.isEditableFeb()).isFalse();
                assertThat(detailResponse.isEditableMar()).isTrue();
                assertThat(detailResponse.isEditableApr()).isFalse();
                assertThat(detailResponse.isEditableDec()).isFalse();
        }

        @Test
        @DisplayName("FreezingPotential 없을 때 연도가 다른 detail은 모든 월이 수정 불가다")
        void noFreezing_differentYear_allFalse() {
                // given
                MeasurePotential potential = potentialOf(200L, 2);
                MeasurePotentialDetail detail = detailOf(2000L, 2025); // 작년

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                                .thenReturn(List.of(detail));
                when(freezingPotentialQueryPort.findActiveByBusinessId(BUSINESS_ID))
                                .thenReturn(Optional.empty());

                // when
                var detailResponse = getPotentialDetail();

                // then - 2025년이라 현재 연월(2026/3)과 불일치 → 전부 false
                assertThat(detailResponse.isEditableJan()).isFalse();
                assertThat(detailResponse.isEditableMar()).isFalse();
                assertThat(detailResponse.isEditableDec()).isFalse();
        }

        // ── FreezingPotential 있을 때 ────────────────────────────────────────────

        @Test
        @DisplayName("FreezingPotential(2026/02) 이하 월은 false, 초과 월은 true다")
        void withFreezing_belowOrEqualFreezing_false_aboveTrue() {
                // given - freezing: 2026/02 → Jan, Feb = false, Mar~ = true
                MeasurePotential potential = potentialOf(200L, 2);
                MeasurePotentialDetail detail = detailOf(2000L, 2026);

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                                .thenReturn(List.of(detail));
                when(freezingPotentialQueryPort.findActiveByBusinessId(BUSINESS_ID))
                                .thenReturn(Optional.of(freezingOf(2026, 2)));

                // when
                var detailResponse = getPotentialDetail();

                // then
                assertThat(detailResponse.isEditableJan()).isFalse(); // 1월 <= freezing(2월)
                assertThat(detailResponse.isEditableFeb()).isFalse(); // 2월 == freezing
                assertThat(detailResponse.isEditableMar()).isTrue();  // 3월 > freezing
                assertThat(detailResponse.isEditableApr()).isTrue();
                assertThat(detailResponse.isEditableDec()).isTrue();
        }

        @Test
        @DisplayName("FreezingPotential(2026/02)일 때 이전 연도(2025) detail은 모든 월이 false다")
        void withFreezing_previousYear_allFalse() {
                // given
                MeasurePotential potential = potentialOf(200L, 2);
                MeasurePotentialDetail detail = detailOf(2000L, 2025); // 동결 연도보다 이전

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                                .thenReturn(List.of(detail));
                when(freezingPotentialQueryPort.findActiveByBusinessId(BUSINESS_ID))
                                .thenReturn(Optional.of(freezingOf(2026, 2)));

                // when
                var detailResponse = getPotentialDetail();

                // then - 2025 < 2026(freezing year) → 전부 false
                assertThat(detailResponse.isEditableJan()).isFalse();
                assertThat(detailResponse.isEditableMar()).isFalse();
                assertThat(detailResponse.isEditableDec()).isFalse();
        }

        @Test
        @DisplayName("FreezingPotential(2026/02)일 때 이후 연도(2027) detail은 모든 월이 true다")
        void withFreezing_futureYear_allTrue() {
                // given
                MeasurePotential potential = potentialOf(200L, 2);
                MeasurePotentialDetail detail = detailOf(2000L, 2027); // 동결 연도보다 이후

                when(measurePotentialPlanQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of());
                when(measurePotentialQueryPort.findActiveByNodeMeasureId(NODE_MEASURE_ID))
                                .thenReturn(List.of(potential));
                when(measurePotentialDetailQueryPort.findByMeasurePotentialId(200L))
                                .thenReturn(List.of(detail));
                when(freezingPotentialQueryPort.findActiveByBusinessId(BUSINESS_ID))
                                .thenReturn(Optional.of(freezingOf(2026, 2)));

                // when
                var detailResponse = getPotentialDetail();

                // then - 2027 > 2026(freezing year) → 전부 true
                assertThat(detailResponse.isEditableJan()).isTrue();
                assertThat(detailResponse.isEditableMar()).isTrue();
                assertThat(detailResponse.isEditableDec()).isTrue();
        }

        @Test
        @DisplayName("NodeMeasure가 존재하지 않으면 CustomApiException이 발생한다")
        void nodeMeasureNotFound_throwsException() {
                // given
                when(nodeMeasureQueryPort.findById(NODE_MEASURE_ID)).thenReturn(Optional.empty());

                // when & then
                assertThatThrownBy(() -> potentialExecutionQueryService.getPotentials(NODE_MEASURE_ID,"ko"))
                                .isInstanceOf(CustomApiException.class);
        }

        // ── Helper ────────────────────────────────────────────────────────────────

        private MeasurePotential potentialOf(Long id, int trackingId) {
                MeasurePotential p = new MeasurePotential();
                p.setId(id);
                p.setTrackingId(trackingId);
                p.setMeasureAccountCode("ACC_0" + trackingId);
                p.setMeasureAccountName("Account " + trackingId);
                return p;
        }

        private PotentialExecutionDetailItemResponse getPotentialDetail() {
                PotentialExecutionSectionResponse response = potentialExecutionQueryService
                                .getPotentials(NODE_MEASURE_ID, "ko");
                return response.getExecutionList().get(0).getDetails().get(0);
        }
}
