package com.lge.winx.biz.measure.coststructure.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("CostStructureMeasureData 테스트")
class CostStructureMeasureDataTest {

    // ── Fixture ──────────────────────────────────────────────────────────────

    private MonthlyAmounts uniformMonthly(BigDecimal monthly) {
        BigDecimal total = monthly.multiply(BigDecimal.valueOf(12));
        return new MonthlyAmounts(total,
                monthly, monthly, monthly, monthly, monthly, monthly,
                monthly, monthly, monthly, monthly, monthly, monthly);
    }

    private ExchangeRateByMonth uniformRate(BigDecimal rate) {
        return new ExchangeRateByMonth(
                rate, rate, rate, rate, rate, rate,
                rate, rate, rate, rate, rate, rate);
    }

    private CostStructureMeasureData measureOf(String currencyCode,
            MonthlyAmounts planAmounts, MonthlyAmounts actfcAmounts) {
        return CostStructureMeasureData.builder()
                .measureId("M-001")
                .measureName("테스트 Measure")
                .accountCode("AC001")
                .accountName("테스트 계정")
                .currencyCode(currencyCode)
                .planAmounts(planAmounts)
                .actfcAmounts(actfcAmounts)
                .build();
    }

    private BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    // ── applyExchangeRate ────────────────────────────────────────────────────

    @Nested
    @DisplayName("applyExchangeRate")
    class ApplyExchangeRateTest {

        @Test
        @DisplayName("KRW - 맵에 없으면 원본 금액 그대로 반환")
        void krw_notInMap_returnsOriginalAmounts() {
            CostStructureMeasureData data = measureOf("KRW",
                    uniformMonthly(bd(100)), uniformMonthly(bd(200)));

            CostStructureMeasureData result = data.applyExchangeRate(Map.of());

            assertThat(result.getPlanAmounts().jan()).isEqualByComparingTo(bd(100));
            assertThat(result.getPlanAmounts().total()).isEqualByComparingTo(bd(1200));
            assertThat(result.getActfcAmounts().jan()).isEqualByComparingTo(bd(200));
            assertThat(result.getActfcAmounts().total()).isEqualByComparingTo(bd(2400));
        }

        @Test
        @DisplayName("USD - 환율 적용 후 월별 금액 × rate, total 재계산")
        void usd_rateApplied_monthlyMultipliedAndTotalRecalculated() {
            CostStructureMeasureData data = measureOf("USD",
                    uniformMonthly(bd(100)), uniformMonthly(bd(50)));
            Map<String, ExchangeRateByMonth> rateMap = Map.of("USD", uniformRate(bd(1300)));

            CostStructureMeasureData result = data.applyExchangeRate(rateMap);

            // plan: 100 * 1300 = 130,000 / month, total = 1,560,000
            assertThat(result.getPlanAmounts().jan()).isEqualByComparingTo(bd(130_000));
            assertThat(result.getPlanAmounts().total()).isEqualByComparingTo(bd(1_560_000));
            // actfc: 50 * 1300 = 65,000 / month, total = 780,000
            assertThat(result.getActfcAmounts().jan()).isEqualByComparingTo(bd(65_000));
            assertThat(result.getActfcAmounts().total()).isEqualByComparingTo(bd(780_000));
        }

        @Test
        @DisplayName("currencyCode가 null이면 환율 미적용, 원본 금액 반환")
        void nullCurrencyCode_returnsOriginalAmounts() {
            CostStructureMeasureData data = measureOf(null,
                    uniformMonthly(bd(100)), MonthlyAmounts.ZERO);
            Map<String, ExchangeRateByMonth> rateMap = Map.of("USD", uniformRate(bd(1300)));

            CostStructureMeasureData result = data.applyExchangeRate(rateMap);

            assertThat(result.getPlanAmounts().jan()).isEqualByComparingTo(bd(100));
        }

        @Test
        @DisplayName("반환된 객체의 나머지 필드(measureId, accountCode 등)는 그대로 유지")
        void otherFieldsPreserved() {
            CostStructureMeasureData data = measureOf("USD",
                    uniformMonthly(bd(100)), MonthlyAmounts.ZERO);

            CostStructureMeasureData result = data.applyExchangeRate(Map.of());

            assertThat(result.getMeasureId()).isEqualTo("M-001");
            assertThat(result.getMeasureName()).isEqualTo("테스트 Measure");
            assertThat(result.getAccountCode()).isEqualTo("AC001");
            assertThat(result.getAccountName()).isEqualTo("테스트 계정");
            assertThat(result.getCurrencyCode()).isEqualTo("USD");
        }
    }
}
