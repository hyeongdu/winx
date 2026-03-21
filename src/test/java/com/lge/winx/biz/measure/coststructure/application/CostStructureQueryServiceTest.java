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
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccount1RowResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;
import com.lge.winx.biz.measure.coststructure.application.helper.AccountInfoEnrichHelper;
import com.lge.winx.biz.measure.coststructure.application.helper.ExchangeRateMapHelper;
import com.lge.winx.biz.measure.coststructure.domain.CostStructureMeasureData;
import com.lge.winx.biz.measure.coststructure.domain.ExchangeRateByMonth;
import com.lge.winx.biz.measure.coststructure.domain.MonthlyAmounts;
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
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
    private ExchangeRateMapHelper exchangeRateMapHelper;

    @Mock
    private AccountInfoEnrichHelper accountInfoEnrichHelper;

    @InjectMocks
    private CostStructureQueryService service;

    // ── Fixture ──────────────────────────────────────────────────────────────

    private CostStructureSearchRequest requestOf(DisplayType displayType) {
        CostStructureSearchRequest req = new CostStructureSearchRequest();
        req.setBusinessId(1L);
        req.setYear(2025);
        req.setDisplayType(displayType);
        return req;
    }

    private CostStructureMeasureData krwMeasureOf(String measureId, String account2Code,
            BigDecimal planMonthly, BigDecimal actfcMonthly) {
        return krwMeasureOf(measureId, account2Code, "AC-PARENT", account2Code + "대분류",
                planMonthly, actfcMonthly);
    }

    private CostStructureMeasureData krwMeasureOf(String measureId, String account2Code,
            String account1Code, String account1Name,
            BigDecimal planMonthly, BigDecimal actfcMonthly) {
        return CostStructureMeasureData.builder()
                .measureId(measureId)
                .measureName("테스트 Measure " + measureId)
                .account2Code(account2Code)
                .account2Name("테스트 중분류 " + account2Code)
                .account1Code(account1Code)
                .account1Name(account1Name)
                .currencyCode("KRW")
                .planAmounts(uniformMonthly(planMonthly))
                .actfcAmounts(uniformMonthly(actfcMonthly))
                .build();
    }

    private CostStructureMeasureData foreignMeasureOf(String measureId, String account2Code,
            String currencyCode, BigDecimal planMonthly, BigDecimal actfcMonthly) {
        return CostStructureMeasureData.builder()
                .measureId(measureId)
                .measureName("외화 Measure " + measureId)
                .account2Code(account2Code)
                .account2Name("외화 중분류 " + account2Code)
                .account1Code("AC-PARENT")
                .account1Name("외화 대분류")
                .currencyCode(currencyCode)
                .planAmounts(uniformMonthly(planMonthly))
                .actfcAmounts(uniformMonthly(actfcMonthly))
                .build();
    }

    private MonthlyAmounts uniformMonthly(BigDecimal monthly) {
        BigDecimal total = monthly.multiply(BigDecimal.valueOf(12));
        return new MonthlyAmounts(total,
                monthly, monthly, monthly, monthly, monthly, monthly,
                monthly, monthly, monthly, monthly, monthly, monthly);
    }

    private ExchangeRateByMonth uniformExchangeRateOf(BigDecimal rate) {
        return new ExchangeRateByMonth(rate, rate, rate, rate, rate, rate,
                rate, rate, rate, rate, rate, rate);
    }

    private void mockEnrichAccountInfoPassthrough() {
        when(accountInfoEnrichHelper.enrich(any(), any()))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    /** account1Name으로 행 조회 */
    private CostStructureAccount1RowResponse findByAccount1Name(
            List<CostStructureAccount1RowResponse> rows, String name) {
        return rows.stream()
                .filter(r -> name.equals(r.getAccount1Name()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Row not found: " + name));
    }

    /** account2Code로 행 조회 */
    private CostStructureAccount1RowResponse findByAccount2Code(
            List<CostStructureAccount1RowResponse> rows, String code) {
        return rows.stream()
                .filter(r -> code.equals(r.getAccount2Code()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Row not found: " + code));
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
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), eq(null)))
                    .thenReturn(List.of());
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            verify(costStructureQuerydslRepository).findPlanRows(any(), eq(null));
            // 데이터 없을 때: Operating Income + Ordinary Profit 2행
            assertThat(result.getRows()).hasSize(2);
            assertThat(result.getRows().get(0).getAccount1Name()).isEqualTo("Operating Income");
            assertThat(result.getRows().get(1).getAccount1Name()).isEqualTo("Ordinary Profit");
        }

        @Test
        @DisplayName("initiativeIds 빈 리스트 반환 → repository 호출 없이 빈 응답 반환")
        void emptyInitiativeIds_returnsEmptyWithoutCallingRepository() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(List.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            verify(costStructureQuerydslRepository, never()).findPlanRows(any(), any());
            verify(costStructureQuerydslRepository, never()).findActFcRows(any(), any());
            verify(costStructureQuerydslRepository, never()).findBothRows(any(), any());
            assertThat(result.getRows()).isEmpty();
        }
    }

    // ── 2. KRW 단일 통화 ─────────────────────────────────────────────────────

    @Nested
    @DisplayName("KRW 단일 통화 - 환율 변환 없음")
    class KrwOnlyTest {

        @Test
        @DisplayName("PLAN - KRW measure 1건 → account2 소계 금액 정확")
        void plan_krwMeasure_amountPreserved() {
            // flat: [account1Header, account2Row(AC001), OperatingIncome, NonOperatingProfit, OrdinaryProfit] = 5건
            CostStructureMeasureData measure = krwMeasureOf("M-001", "AC001", bd(100), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measure));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getRows()).hasSize(5);

            CostStructureAccount1RowResponse account2Row = findByAccount2Code(result.getRows(), "AC001");
            assertThat(account2Row.getTotalAmount()).isEqualByComparingTo(bd(1200));
            assertThat(account2Row.getAmountJan()).isEqualByComparingTo(bd(100));
        }

        @Test
        @DisplayName("ACTFC - KRW measure 1건 → account2 소계 금액 정확")
        void actfc_krwMeasure_amountPreserved() {
            CostStructureMeasureData measure = krwMeasureOf("M-002", "AC001", BigDecimal.ZERO, bd(200));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findActFcRows(any(), any()))
                    .thenReturn(List.of(measure));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.ACTFC));

            assertThat(result.getRows()).hasSize(5);
            CostStructureAccount1RowResponse account2Row = findByAccount2Code(result.getRows(), "AC001");
            assertThat(account2Row.getTotalAmount()).isEqualByComparingTo(bd(2400));
            assertThat(account2Row.getAmountJan()).isEqualByComparingTo(bd(200));
        }

        @Test
        @DisplayName("BOTH - KRW measure 1건 → plan/actfc 금액 그대로 반환")
        void both_krwMeasure_planAndActfcPreserved() {
            CostStructureMeasureData measure = krwMeasureOf("M-003", "AC001", bd(100), bd(150));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findBothRows(any(), any()))
                    .thenReturn(List.of(measure));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.BOTH));

            assertThat(result.getRows()).hasSize(5);
            CostStructureAccount1RowResponse account2Row = findByAccount2Code(result.getRows(), "AC001");
            assertThat(account2Row.getTotalAmountPlan()).isEqualByComparingTo(bd(1200));
            assertThat(account2Row.getTotalAmountActfc()).isEqualByComparingTo(bd(1800));
            assertThat(account2Row.getTotalAmount()).isNull();
        }
    }

    // ── 3. 외화 환율 변환 ────────────────────────────────────────────────────

    @Nested
    @DisplayName("외화 환율 변환")
    class ForeignCurrencyConversionTest {

        @Test
        @DisplayName("USD measure 1건 (PLAN) → exchangeRateMapHelper.build 1회 호출, 월별 금액 × 환율 적용 검증")
        void plan_usdMeasure_exchangeRateApplied() {
            // USD planMonthly = 100, rate = 1300 → 변환 후 월별 = 130,000, total = 1,560,000
            CostStructureMeasureData measure =
                    foreignMeasureOf("M-USD-001", "AC001", "USD", bd(100), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measure));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any()))
                    .thenReturn(Map.of("USD", uniformExchangeRateOf(bd(1300))));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            verify(exchangeRateMapHelper, times(1)).build(any(), any(), any());

            assertThat(result.getRows()).hasSize(5);
            CostStructureAccount1RowResponse account2Row = findByAccount2Code(result.getRows(), "AC001");
            assertThat(account2Row.getAmountJan()).isEqualByComparingTo(bd(130_000));
            assertThat(account2Row.getAmountDec()).isEqualByComparingTo(bd(130_000));
            assertThat(account2Row.getTotalAmount()).isEqualByComparingTo(bd(1_560_000));
        }

        @Test
        @DisplayName("USD + EUR 혼재 (PLAN) → exchangeRateMapHelper.build 1회만 호출 (복수 통화 일괄 처리)")
        void plan_usdAndEurMixed_exchangeRateCalledOnce() {
            CostStructureMeasureData usdMeasure =
                    foreignMeasureOf("M-USD-002", "AC001", "USD", bd(100), BigDecimal.ZERO);
            CostStructureMeasureData eurMeasure =
                    foreignMeasureOf("M-EUR-001", "AC002", "EUR", bd(200), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(usdMeasure, eurMeasure));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any()))
                    .thenReturn(Map.of(
                            "USD", uniformExchangeRateOf(bd(1300)),
                            "EUR", uniformExchangeRateOf(bd(1400))));

            service.getCostStructure(requestOf(DisplayType.PLAN));

            verify(exchangeRateMapHelper, times(1)).build(any(), any(), any());
        }
    }

    // ── 4. 집계 (account1 → account2 2단계 그룹핑) ──────────────────────────

    @Nested
    @DisplayName("집계 - account1/account2 2단계 그룹핑")
    class AccountGroupingTest {

        @Test
        @DisplayName("같은 account1/account2의 measure 2건 → account2 소계 합산")
        void sameAccount_twoMeasures_account2SubtotalSummed() {
            // flat: [account1Header(AC00), account2Row(AC001), OperatingIncome, NonOperatingProfit, OrdinaryProfit] = 5건
            CostStructureMeasureData measureA = krwMeasureOf("M-A", "AC001", "AC00", "대분류",
                    bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureB = krwMeasureOf("M-B", "AC001", "AC00", "대분류",
                    bd(200), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measureA, measureB));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getRows()).hasSize(5);

            // account1 헤더 검증
            CostStructureAccount1RowResponse account1Header = result.getRows().get(0);
            assertThat(account1Header.getAccount1Code()).isEqualTo("AC00");
            assertThat(account1Header.getAccount2Code()).isEmpty();

            // account2 소계 월별 = 100 + 200 = 300
            CostStructureAccount1RowResponse account2Row = findByAccount2Code(result.getRows(), "AC001");
            assertThat(account2Row.getAmountJan()).isEqualByComparingTo(bd(300));
            assertThat(account2Row.getTotalAmount()).isEqualByComparingTo(bd(3600));

            // account1 소계도 동일
            assertThat(account1Header.getAmountJan()).isEqualByComparingTo(bd(300));
            assertThat(account1Header.getTotalAmount()).isEqualByComparingTo(bd(3600));
        }

        @Test
        @DisplayName("같은 account1, 다른 account2의 measure 2건 → account1 헤더 1개, account2 행 2개")
        void sameAccount1DifferentAccount2() {
            // flat: [account1Header(AC00), account2(AC001), account2(AC002), OperatingIncome, NonOperatingProfit, OrdinaryProfit] = 6건
            CostStructureMeasureData measureA = krwMeasureOf("M-A", "AC001", "AC00", "대분류",
                    bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureB = krwMeasureOf("M-B", "AC002", "AC00", "대분류",
                    bd(200), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measureA, measureB));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getRows()).hasSize(6);

            CostStructureAccount1RowResponse account1Header = result.getRows().get(0);
            assertThat(account1Header.getAccount1Code()).isEqualTo("AC00");
            assertThat(account1Header.getAccount2Code()).isEmpty();

            // account1 소계 = 100 + 200 = 300 / 월
            assertThat(account1Header.getAmountJan()).isEqualByComparingTo(bd(300));
            assertThat(account1Header.getTotalAmount()).isEqualByComparingTo(bd(3600));
        }

        @Test
        @DisplayName("다른 account1의 measure 2건 → account1 헤더 2개")
        void differentAccount1() {
            // flat: [account1Header(AC00), account2(AC001), account1Header(AC10), account2(AC002),
            //        OperatingIncome, NonOperatingProfit, OrdinaryProfit] = 7건
            CostStructureMeasureData measureA = krwMeasureOf("M-A", "AC001", "AC00", "대분류1",
                    bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureB = krwMeasureOf("M-B", "AC002", "AC10", "대분류2",
                    bd(200), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measureA, measureB));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getRows()).hasSize(7);
            assertThat(result.getRows().get(0).getAccount1Code()).isEqualTo("AC00");
            assertThat(result.getRows().get(2).getAccount1Code()).isEqualTo("AC10");
        }
    }

    // ── 5. 합계 행 검증 ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("합계 행 검증 - Operating Income / Non-Operating Profit / Ordinary Profit")
    class SummaryRowTest {

        @Test
        @DisplayName("PLAN - Operating Income 행 월별/연간 합계 정확")
        void plan_operatingIncomeVerified() {
            // AC001: 100/월 (2건), AC002: 300/월 → Operating Income = 500/월, 6000/년
            CostStructureMeasureData measureA1 = krwMeasureOf("M-A1", "AC001", "AC00", "대분류",
                    bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureA2 = krwMeasureOf("M-A2", "AC001", "AC00", "대분류",
                    bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureB1 = krwMeasureOf("M-B1", "AC002", "AC00", "대분류",
                    bd(300), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measureA1, measureA2, measureB1));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            CostStructureAccount1RowResponse operatingIncome =
                    findByAccount1Name(result.getRows(), "Operating Income");
            assertThat(operatingIncome.getAmountJan()).isEqualByComparingTo(bd(500));
            assertThat(operatingIncome.getAmountDec()).isEqualByComparingTo(bd(500));
            assertThat(operatingIncome.getTotalAmount()).isEqualByComparingTo(bd(6000));
            // PLAN 모드에서 BOTH 전용 필드는 null
            assertThat(operatingIncome.getTotalAmountPlan()).isNull();
            assertThat(operatingIncome.getTotalAmountActfc()).isNull();
        }

        @Test
        @DisplayName("BOTH - Operating Income 행 totalAmountPlan 및 totalAmountActfc 검증")
        void both_operatingIncomeVerified() {
            CostStructureMeasureData measure = krwMeasureOf("M-BOTH-001", "AC001", bd(100), bd(150));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findBothRows(any(), any()))
                    .thenReturn(List.of(measure));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.BOTH));

            CostStructureAccount1RowResponse operatingIncome =
                    findByAccount1Name(result.getRows(), "Operating Income");
            assertThat(operatingIncome.getTotalAmountPlan()).isEqualByComparingTo(bd(1200));
            assertThat(operatingIncome.getTotalAmountActfc()).isEqualByComparingTo(bd(1800));
            assertThat(operatingIncome.getTotalAmount()).isNull();
            assertThat(operatingIncome.getAmountJanPlan()).isEqualByComparingTo(bd(100));
            assertThat(operatingIncome.getAmountJanActfc()).isEqualByComparingTo(bd(150));
        }

        @Test
        @DisplayName("account1 소계가 하위 account2 소계의 합과 일치하고 Operating Income도 동일")
        void account1Subtotal_equalsSumOfAccount2Subtotals() {
            // AC001=100/월, AC002=300/월 → account1 소계 = 400/월, Operating Income = 400/월
            CostStructureMeasureData measureA = krwMeasureOf("M-A", "AC001", "AC00", "대분류",
                    bd(100), BigDecimal.ZERO);
            CostStructureMeasureData measureB = krwMeasureOf("M-B", "AC002", "AC00", "대분류",
                    bd(300), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(measureA, measureB));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // [account1Header(AC00), account2(AC001), account2(AC002), OperatingIncome, NonOperatingProfit, OrdinaryProfit] = 6건
            assertThat(result.getRows()).hasSize(6);

            CostStructureAccount1RowResponse account1Header = result.getRows().get(0);
            assertThat(account1Header.getAmountJan()).isEqualByComparingTo(bd(400));
            assertThat(account1Header.getTotalAmount()).isEqualByComparingTo(bd(4800));

            CostStructureAccount1RowResponse operatingIncome =
                    findByAccount1Name(result.getRows(), "Operating Income");
            assertThat(operatingIncome.getAmountJan()).isEqualByComparingTo(bd(400));
            assertThat(operatingIncome.getTotalAmount()).isEqualByComparingTo(bd(4800));
        }

        @Test
        @DisplayName("AC0051 있을 때 - Operating Income 제외, AC0051 부모-자식 구조, Ordinary Profit 검증")
        void ac0051_operatingIncomeExcluded_parentChildAndOrdinaryCorrect() {
            // AC001: 100/월, AC0051: 500/월 (부모: AC-OP, "비영업")
            // Operating Income = 100/월 (AC001만)
            // Non-Operating: account1Header(AC-OP) + account2Row(AC0051) 500/월
            // Ordinary Profit = 600/월 (전체 합산)
            CostStructureMeasureData normalMeasure = krwMeasureOf("M-A", "AC001", "AC00", "영업비용",
                    bd(100), BigDecimal.ZERO);
            CostStructureMeasureData ac0051Measure = krwMeasureOf("M-B", "AC0051", "AC-OP", "비영업",
                    bd(500), BigDecimal.ZERO);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(costStructureQuerydslRepository.findPlanRows(any(), any()))
                    .thenReturn(List.of(normalMeasure, ac0051Measure));
            mockEnrichAccountInfoPassthrough();
            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            // [account1Header(AC00), account2(AC001), OperatingIncome,
            //  account1Header(AC-OP), account2(AC0051), OrdinaryProfit] = 6건
            assertThat(result.getRows()).hasSize(6);

            List<CostStructureAccount1RowResponse> rows = result.getRows();

            // 순서 검증
            assertThat(rows.get(2).getAccount1Name()).isEqualTo("Operating Income");
            // AC0051 부모 헤더: 하드코딩 없이 enriched 데이터 그대로
            assertThat(rows.get(3).getAccount1Code()).isEqualTo("AC-OP");
            assertThat(rows.get(3).getAccount1Name()).isEqualTo("비영업");
            assertThat(rows.get(3).getAccount2Code()).isEmpty();
            assertThat(rows.get(4).getAccount2Code()).isEqualTo("AC0051");
            assertThat(rows.get(5).getAccount1Name()).isEqualTo("Ordinary Profit");

            // 금액 검증
            CostStructureAccount1RowResponse operatingIncome =
                    findByAccount1Name(result.getRows(), "Operating Income");
            assertThat(operatingIncome.getAmountJan()).isEqualByComparingTo(bd(100));
            assertThat(operatingIncome.getTotalAmount()).isEqualByComparingTo(bd(1200));

            // AC0051 부모 헤더 소계 = AC0051 합산
            assertThat(rows.get(3).getAmountJan()).isEqualByComparingTo(bd(500));
            assertThat(rows.get(3).getTotalAmount()).isEqualByComparingTo(bd(6000));

            CostStructureAccount1RowResponse ordinaryProfit =
                    findByAccount1Name(result.getRows(), "Ordinary Profit");
            assertThat(ordinaryProfit.getAmountJan()).isEqualByComparingTo(bd(600));
            assertThat(ordinaryProfit.getTotalAmount()).isEqualByComparingTo(bd(7200));
        }
    }
}
