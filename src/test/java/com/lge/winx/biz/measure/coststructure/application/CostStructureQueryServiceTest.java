package com.lge.winx.biz.measure.coststructure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountRowResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;
import com.lge.winx.biz.measure.coststructure.domain.CostStructureMeasureData;
import com.lge.winx.biz.measure.coststructure.domain.MonthlyAmounts;
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import com.lge.winx.fx.api.dto.ExchangeRateByYearResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import java.math.BigDecimal;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@Slf4j
@ExtendWith(MockitoExtension.class)
@DisplayName("CostStructureQueryService 테스트")
class CostStructureQueryServiceTest {

    @Mock
    private CostStructureQuerydslRepository costStructureQuerydslRepository;

    @Mock
    private InitiativeContextQueryPort initiativeContextQueryPort;

    @Mock
    private ExchangeRateQueryUseCase exchangeRateQueryService;

    @InjectMocks
    private CostStructureQueryService service;

    // ── Fixture ──────────────────────────────────────────────────────────────

    /**
     * 기본 CostStructureSearchRequest 생성
     */
    private CostStructureSearchRequest requestOf(DisplayType displayType) {
        CostStructureSearchRequest req = new CostStructureSearchRequest();
        req.setBusinessId(1L);
        req.setYear(2025);
        req.setDisplayType(displayType);
        return req;
    }

    /**
     * KRW 통화 CostStructureMeasureData 생성.
     * 12개월 모두 동일 금액(planMonthly, actfcMonthly)으로 구성하고 total = monthly * 12 로 설정.
     */
    private CostStructureMeasureData krwMeasureOf(String measureId, String accountCode,
            BigDecimal planMonthly, BigDecimal actfcMonthly) {
        return CostStructureMeasureData.builder()
                .measureId(measureId)
                .measureName("테스트 Measure " + measureId)
                .accountCode(accountCode)
                .accountName("테스트 계정 " + accountCode)
                .currencyCode("KRW")
                .planAmounts(uniformMonthly(planMonthly))
                .actfcAmounts(uniformMonthly(actfcMonthly))
                .build();
    }

    /**
     * 외화 CostStructureMeasureData 생성.
     * 12개월 모두 동일 금액으로 구성.
     */
    private CostStructureMeasureData foreignMeasureOf(String measureId, String accountCode,
            String currencyCode, BigDecimal planMonthly, BigDecimal actfcMonthly) {
        return CostStructureMeasureData.builder()
                .measureId(measureId)
                .measureName("외화 Measure " + measureId)
                .accountCode(accountCode)
                .accountName("외화 계정 " + accountCode)
                .currencyCode(currencyCode)
                .planAmounts(uniformMonthly(planMonthly))
                .actfcAmounts(uniformMonthly(actfcMonthly))
                .build();
    }

    /**
     * 12개월 모두 동일 금액으로 구성된 MonthlyAmounts 생성 (total = monthly * 12)
     */
    private MonthlyAmounts uniformMonthly(BigDecimal monthly) {
        BigDecimal total = monthly.multiply(BigDecimal.valueOf(12));
        return new MonthlyAmounts(total,
                monthly, monthly, monthly, monthly, monthly, monthly,
                monthly, monthly, monthly, monthly, monthly, monthly);
    }

    /**
     * 단일 환율(rate)로 12개월 모두 동일하게 구성된 ExchangeRateQueryResponse 생성
     */
    private ExchangeRateQueryResponse uniformRateResponseOf(int year, BigDecimal rate) {
        ExchangeRateByYearResponse byYear = ExchangeRateByYearResponse.builder()
                .year(year)
                .jan(rate).feb(rate).mar(rate).apr(rate).may(rate).jun(rate)
                .jul(rate).aug(rate).sep(rate).oct(rate).nov(rate).dec(rate)
                .build();
        return ExchangeRateQueryResponse.builder()
                .byYear(List.of(byYear))
                .build();
    }

    private BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    // ── 1. Initiative 필터 테스트 ─────────────────────────────────────────────

    @Nested
    @DisplayName("Initiative 필터")
    class InitiativeFilterTest {

        @Test
        @DisplayName("initiativeIds null 반환 → repository 호출 시 null 전달 (전체 조회)")
        void nullInitiativeIds_passesNullToRepository() {
            // given
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), eq(null)))
                    .thenReturn(List.of());

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // then
            verify(costStructureQuerydslRepository).findPlanRows(any(), eq(null));
            assertThat(result.getRows()).isEmpty();
        }

        @Test
        @DisplayName("initiativeIds 빈 리스트 반환 → repository 호출 없이 빈 응답 반환")
        void emptyInitiativeIds_returnsEmptyWithoutCallingRepository() {
            // given
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(List.of());

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // then
            verify(costStructureQuerydslRepository, never()).findPlanRows(any(), any());
            verify(costStructureQuerydslRepository, never()).findActFcRows(any(), any());
            verify(costStructureQuerydslRepository, never()).findBothRows(any(), any());
            assertThat(result.getRows()).isEmpty();
            assertThat(result.getTotal()).isNull();
        }
    }

    // ── 2. KRW 단일 통화 (환율 조회 없음) ────────────────────────────────────

    @Nested
    @DisplayName("KRW 단일 통화 - 환율 조회 없음")
    class KrwOnlyTest {

        @Test
        @DisplayName("PLAN - KRW measure 1건 → getExchangeRates 미호출, 금액 그대로 반환")
        void plan_krwMeasure_noExchangeRateCall_amountPreserved() {
            // given
            CostStructureMeasureData measure = krwMeasureOf("M-001", "AC001", bd(100), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measure));

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // then - 환율 API 미호출 검증
            verify(exchangeRateQueryService, never()).getExchangeRates(any());

            assertThat(result.getRows()).hasSize(1);
            CostStructureAccountRowResponse row = result.getRows().get(0);
            assertThat(row.getAccountCode()).isEqualTo("AC001");
            // PLAN 단일 모드: 소계 totalAmount = 100 * 12 = 1200
            assertThat(row.getTotalAmount()).isEqualByComparingTo(bd(1200));
            // 1월 소계 = 100
            assertThat(row.getAmountJan()).isEqualByComparingTo(bd(100));
        }

        @Test
        @DisplayName("ACTFC - KRW measure 1건 → getExchangeRates 미호출, 금액 그대로 반환")
        void actfc_krwMeasure_noExchangeRateCall_amountPreserved() {
            // given
            CostStructureMeasureData measure = krwMeasureOf("M-002", "AC001", BigDecimal.ZERO, bd(200));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findActFcRows(any(), any()))
                    .thenReturn(List.of(measure));

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.ACTFC));

            // then - 환율 API 미호출 검증
            verify(exchangeRateQueryService, never()).getExchangeRates(any());

            assertThat(result.getRows()).hasSize(1);
            CostStructureAccountRowResponse row = result.getRows().get(0);
            // ACTFC 단일 모드: 소계 totalAmount = 200 * 12 = 2400
            assertThat(row.getTotalAmount()).isEqualByComparingTo(bd(2400));
            assertThat(row.getAmountJan()).isEqualByComparingTo(bd(200));
        }

        @Test
        @DisplayName("BOTH - KRW measure 1건 → getExchangeRates 미호출, plan/actfc 금액 그대로 반환")
        void both_krwMeasure_noExchangeRateCall_planAndActfcPreserved() {
            // given
            CostStructureMeasureData measure = krwMeasureOf("M-003", "AC001", bd(100), bd(150));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findBothRows(any(), any()))
                    .thenReturn(List.of(measure));

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.BOTH));

            // then - 환율 API 미호출 검증
            verify(exchangeRateQueryService, never()).getExchangeRates(any());

            assertThat(result.getRows()).hasSize(1);
            CostStructureAccountRowResponse row = result.getRows().get(0);
            // BOTH 모드: plan 소계 = 100 * 12 = 1200, actfc 소계 = 150 * 12 = 1800
            assertThat(row.getTotalAmountPlan()).isEqualByComparingTo(bd(1200));
            assertThat(row.getTotalAmountActfc()).isEqualByComparingTo(bd(1800));
            // BOTH 모드에서 단일 totalAmount는 null
            assertThat(row.getTotalAmount()).isNull();
        }
    }

    // ── 3. 외화 환율 변환 ────────────────────────────────────────────────────

    @Nested
    @DisplayName("외화 환율 변환")
    class ForeignCurrencyConversionTest {

        @Test
        @DisplayName("USD measure 1건 (PLAN) → getExchangeRates 1회 호출, 월별 금액 × 환율 적용 검증")
        void plan_usdMeasure_exchangeRateApplied() {
            // given
            // USD planMonthly = 100, rate = 1300 → 변환 후 월별 = 130,000, total = 1,560,000
            CostStructureMeasureData measure =
                    foreignMeasureOf("M-USD-001", "AC001", "USD", bd(100), BigDecimal.ZERO);
            ExchangeRateQueryResponse rateResponse = uniformRateResponseOf(2025, bd(1300));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measure));
            when(exchangeRateQueryService.getExchangeRates(any()))
                    .thenReturn(rateResponse);

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // then - 환율 API 1회 호출 검증
            verify(exchangeRateQueryService, times(1)).getExchangeRates(any());

            assertThat(result.getRows()).hasSize(1);
            CostStructureAccountRowResponse row = result.getRows().get(0);

            // 월별 소계: 100 * 1300 = 130,000
            assertThat(row.getAmountJan()).isEqualByComparingTo(bd(130_000));
            assertThat(row.getAmountDec()).isEqualByComparingTo(bd(130_000));
            // 연 소계: 130,000 * 12 = 1,560,000
            assertThat(row.getTotalAmount()).isEqualByComparingTo(bd(1_560_000));
        }

        @Test
        @DisplayName("USD + EUR 혼재 (PLAN) → currency 종류별로 getExchangeRates 각 1회씩 호출")
        void plan_usdAndEurMixed_exchangeRateCalledPerCurrency() {
            // given
            CostStructureMeasureData usdMeasure =
                    foreignMeasureOf("M-USD-002", "AC001", "USD", bd(100), BigDecimal.ZERO);
            CostStructureMeasureData eurMeasure =
                    foreignMeasureOf("M-EUR-001", "AC002", "EUR", bd(200), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(usdMeasure, eurMeasure));
            // USD, EUR 각각에 대해 환율 응답 반환 (순서대로)
            when(exchangeRateQueryService.getExchangeRates(any()))
                    .thenReturn(uniformRateResponseOf(2025, bd(1300)))
                    .thenReturn(uniformRateResponseOf(2025, bd(1400)));

            // when
            service.getCostStructure(requestOf(DisplayType.PLAN));

            // then - 외화 2종류(USD, EUR) 이므로 총 2회 호출
            verify(exchangeRateQueryService, times(2)).getExchangeRates(any());
        }
    }

    // ── 4. 집계 (accountCode 그룹핑) ─────────────────────────────────────────

    @Nested
    @DisplayName("집계 - accountCode 그룹핑")
    class AccountGroupingTest {

        @Test
        @DisplayName("같은 accountCode의 measure 2건 → rows 1개, items 2개, 소계 정확히 합산")
        void sameAccountCode_twoMeasures_oneRowWithTwoItems_subtotalSummed() {
            // given
            // M-A: planMonthly=100, M-B: planMonthly=200 → 소계 월별=300, 연간=3600
            CostStructureMeasureData measureA = krwMeasureOf("M-A", "AC001", bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureB = krwMeasureOf("M-B", "AC001", bd(200), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measureA, measureB));

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // then
            assertThat(result.getRows()).hasSize(1);
            CostStructureAccountRowResponse row = result.getRows().get(0);
            assertThat(row.getAccountCode()).isEqualTo("AC001");
            assertThat(row.getItems()).hasSize(2);

            // 소계 월별 = 100 + 200 = 300
            assertThat(row.getAmountJan()).isEqualByComparingTo(bd(300));
            assertThat(row.getAmountDec()).isEqualByComparingTo(bd(300));
            // 소계 연간 = 300 * 12 = 3600
            assertThat(row.getTotalAmount()).isEqualByComparingTo(bd(3600));
        }

        @Test
        @DisplayName("다른 accountCode의 measure 2건 → rows 2개")
        void differentAccountCodes_twoMeasures_twoRows() {
            // given
            CostStructureMeasureData measureA = krwMeasureOf("M-A", "AC001", bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureB = krwMeasureOf("M-B", "AC002", bd(200), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measureA, measureB));

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // then
            assertThat(result.getRows()).hasSize(2);
            assertThat(result.getRows().get(0).getAccountCode()).isEqualTo("AC001");
            assertThat(result.getRows().get(1).getAccountCode()).isEqualTo("AC002");
        }
    }

    // ── 5. total 계산 ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("total 계산")
    class TotalCalculationTest {

        @Test
        @DisplayName("PLAN - totalAmount 및 월별 합계 검증")
        void plan_totalAmountAndMonthlyTotalVerified() {
            // given
            // AC001: 100/월 (2건) → 200/월, AC002: 300/월 (1건) → 전체 월별 합계 = 500, 연간 = 6000
            CostStructureMeasureData measureA1 = krwMeasureOf("M-A1", "AC001", bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureA2 = krwMeasureOf("M-A2", "AC001", bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureB1 = krwMeasureOf("M-B1", "AC002", bd(300), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measureA1, measureA2, measureB1));

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // then
            assertThat(result.getTotal()).isNotNull();
            // 전체 월별 합계: 100 + 100 + 300 = 500
            assertThat(result.getTotal().getAmountJan()).isEqualByComparingTo(bd(500));
            assertThat(result.getTotal().getAmountDec()).isEqualByComparingTo(bd(500));
            // 전체 연간 합계: 500 * 12 = 6000
            assertThat(result.getTotal().getTotalAmount()).isEqualByComparingTo(bd(6000));
            // PLAN 모드에서 BOTH 전용 필드는 null
            assertThat(result.getTotal().getTotalAmountPlan()).isNull();
            assertThat(result.getTotal().getTotalAmountActfc()).isNull();
        }

        @Test
        @DisplayName("BOTH - totalAmountPlan 및 totalAmountActfc 검증")
        void both_totalAmountPlanAndActfcVerified() {
            // given
            // plan=100/월, actfc=150/월 → plan 연간=1200, actfc 연간=1800
            CostStructureMeasureData measure = krwMeasureOf("M-BOTH-001", "AC001", bd(100), bd(150));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findBothRows(any(), any()))
                    .thenReturn(List.of(measure));

            // when
            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.BOTH));

            // then
            assertThat(result.getTotal()).isNotNull();
            // BOTH 모드: plan/actfc 각각
            assertThat(result.getTotal().getTotalAmountPlan()).isEqualByComparingTo(bd(1200));
            assertThat(result.getTotal().getTotalAmountActfc()).isEqualByComparingTo(bd(1800));
            // BOTH 모드에서 단일 totalAmount는 null
            assertThat(result.getTotal().getTotalAmount()).isNull();
            // 월별 plan/actfc
            assertThat(result.getTotal().getAmountJanPlan()).isEqualByComparingTo(bd(100));
            assertThat(result.getTotal().getAmountJanActfc()).isEqualByComparingTo(bd(150));
        }
    }
}
