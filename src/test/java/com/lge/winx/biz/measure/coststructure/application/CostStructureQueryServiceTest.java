package com.lge.winx.biz.measure.coststructure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.PeriodType;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountRowResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureItemResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("CostStructureQueryService 테스트")
class CostStructureQueryServiceTest {

    @Mock
    private CostStructureQuerydslRepository repository;

    @InjectMocks
    private CostStructureQueryService service;

    // ── Fixture ──────────────────────────────────────────────────────────────

    /** 월별 데이터가 채워진 CostStructureItemResponse 생성 */
    private CostStructureItemResponse itemOf(String measureId, String accountCode,
            BigDecimal jan, BigDecimal feb, BigDecimal mar,
            BigDecimal apr, BigDecimal may, BigDecimal jun,
            BigDecimal jul, BigDecimal aug, BigDecimal sep,
            BigDecimal oct, BigDecimal nov, BigDecimal dec) {
        BigDecimal total = stream(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        return CostStructureItemResponse.builder()
                .no(1).measureId(measureId).currency("KRW").unit("백만원")
                .totalAmount(total)
                .amountJan(jan).amountFeb(feb).amountMar(mar)
                .amountApr(apr).amountMay(may).amountJun(jun)
                .amountJul(jul).amountAug(aug).amountSep(sep)
                .amountOct(oct).amountNov(nov).amountDec(dec)
                .build();
    }

    /** 월별 items로 AccountRow(소계 포함) 생성 */
    private CostStructureAccountRowResponse accountRowOf(String accountCode, String accountName,
            List<CostStructureItemResponse> items) {
        BigDecimal jan = sumField(items, CostStructureItemResponse::getAmountJan);
        BigDecimal feb = sumField(items, CostStructureItemResponse::getAmountFeb);
        BigDecimal mar = sumField(items, CostStructureItemResponse::getAmountMar);
        BigDecimal apr = sumField(items, CostStructureItemResponse::getAmountApr);
        BigDecimal may = sumField(items, CostStructureItemResponse::getAmountMay);
        BigDecimal jun = sumField(items, CostStructureItemResponse::getAmountJun);
        BigDecimal jul = sumField(items, CostStructureItemResponse::getAmountJul);
        BigDecimal aug = sumField(items, CostStructureItemResponse::getAmountAug);
        BigDecimal sep = sumField(items, CostStructureItemResponse::getAmountSep);
        BigDecimal oct = sumField(items, CostStructureItemResponse::getAmountOct);
        BigDecimal nov = sumField(items, CostStructureItemResponse::getAmountNov);
        BigDecimal dec = sumField(items, CostStructureItemResponse::getAmountDec);
        return CostStructureAccountRowResponse.builder()
                .accountCode(accountCode).accountName(accountName)
                .totalAmount(stream(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec))
                .amountJan(jan).amountFeb(feb).amountMar(mar)
                .amountApr(apr).amountMay(may).amountJun(jun)
                .amountJul(jul).amountAug(aug).amountSep(sep)
                .amountOct(oct).amountNov(nov).amountDec(dec)
                .items(items)
                .build();
    }

    private BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    private BigDecimal stream(BigDecimal... values) {
        BigDecimal sum = BigDecimal.ZERO;
        for (BigDecimal v : values)
            if (v != null)
                sum = sum.add(v);
        return sum;
    }

    private BigDecimal sumField(List<CostStructureItemResponse> items,
            java.util.function.Function<CostStructureItemResponse, BigDecimal> fn) {
        return items.stream().map(fn).filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private CostStructureSearchRequest requestOf(DisplayType displayType, PeriodType period) {
        CostStructureSearchRequest req = new CostStructureSearchRequest();
        req.setBusinessId(1L);
        req.setDisplayType(displayType);
        req.setPeriod(period);
        return req;
    }

    // ── DisplayType 분기 테스트 ──────────────────────────────────────────────

    @Nested
    @DisplayName("DisplayType 분기")
    class DisplayTypeTest {

        @Test
        @DisplayName("PLAN → findPlanRows 호출")
        void plan_callsFindPlanRows() {
            CostStructureAccountRowResponse row = accountRowOf("AC001", "지급수수료",
                    List.of(itemOf("M-001", "AC001",
                            bd(10), bd(10), bd(10), bd(10), bd(10), bd(10),
                            bd(10), bd(10), bd(10), bd(10), bd(10), bd(10))));
            when(repository.countNodeMeasures(any())).thenReturn(1L);
            when(repository.findPlanRows(any())).thenReturn(List.of(row));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, null));

            assertThat(result.getRows()).hasSize(1);
            assertThat(result.getRows().get(0).getAccountCode()).isEqualTo("AC001");
        }

        @Test
        @DisplayName("ACTFC → findActFcRows 호출")
        void actfc_callsFindActFcRows() {
            CostStructureAccountRowResponse row = accountRowOf("AC002", "Manufacturing",
                    List.of(itemOf("M-002", "AC002",
                            bd(20), bd(20), bd(20), bd(20), bd(20), bd(20),
                            bd(20), bd(20), bd(20), bd(20), bd(20), bd(20))));
            when(repository.countNodeMeasures(any())).thenReturn(1L);
            when(repository.findActFcRows(any())).thenReturn(List.of(row));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.ACTFC, null));

            assertThat(result.getRows()).hasSize(1);
            assertThat(result.getRows().get(0).getAccountCode()).isEqualTo("AC002");
        }

        @Test
        @DisplayName("BOTH → findBothRows 호출")
        void both_callsFindBothRows() {
            CostStructureAccountRowResponse planRow = accountRowOf("AC001", "지급수수료",
                    List.of(itemOf("M-001", "AC001",
                            bd(10), bd(10), bd(10), bd(10), bd(10), bd(10),
                            bd(10), bd(10), bd(10), bd(10), bd(10), bd(10))));
            CostStructureAccountRowResponse actRow = accountRowOf("AC002", "Manufacturing",
                    List.of(itemOf("M-002", "AC002",
                            bd(20), bd(20), bd(20), bd(20), bd(20), bd(20),
                            bd(20), bd(20), bd(20), bd(20), bd(20), bd(20))));
            when(repository.countNodeMeasures(any())).thenReturn(2L);
            when(repository.findBothRows(any())).thenReturn(List.of(planRow, actRow));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.BOTH, null));

            assertThat(result.getRows()).hasSize(2);
        }

        @Test
        @DisplayName("displayType null → 기본값 PLAN 처리")
        void nullDisplayType_defaultsToPlan() {
            when(repository.countNodeMeasures(any())).thenReturn(0L);
            when(repository.findPlanRows(any())).thenReturn(List.of());

            CostStructureResponse result = service.getCostStructure(requestOf(null, null));

            assertThat(result.getRows()).isEmpty();
        }
    }

    // ── 전체 합계(total) 테스트 ──────────────────────────────────────────────

    @Nested
    @DisplayName("전체 합계 (기타KPI 제외)")
    class TotalTest {

        @Test
        @DisplayName("기타KPI(AC0000) 제외 후 나머지 합산")
        void total_excludesAC0000() {
            // AC001: Jan=10/month, AC0000: Jan=999 (기타, 제외)
            CostStructureItemResponse normalItem = itemOf("M-001", "AC001",
                    bd(10), bd(10), bd(10), bd(10), bd(10), bd(10),
                    bd(10), bd(10), bd(10), bd(10), bd(10), bd(10));
            CostStructureItemResponse etcItem = itemOf("M-ETC", "AC0000",
                    bd(999), bd(999), bd(999), bd(999), bd(999), bd(999),
                    bd(999), bd(999), bd(999), bd(999), bd(999), bd(999));

            CostStructureAccountRowResponse normalRow = accountRowOf("AC001", "지급수수료", List.of(normalItem));
            CostStructureAccountRowResponse etcRow = accountRowOf("AC0000", "기타KPI", List.of(etcItem));

            when(repository.countNodeMeasures(any())).thenReturn(2L);
            when(repository.findPlanRows(any())).thenReturn(List.of(normalRow, etcRow));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, PeriodType.MONTHLY));

            // total에는 AC001만 포함 (10 * 12 = 120)
            assertThat(result.getTotal().getTotalAmount()).isEqualByComparingTo(bd(120));
            assertThat(result.getTotal().getAmountJan()).isEqualByComparingTo(bd(10));
        }

        @Test
        @DisplayName("rows가 비어있으면 total은 모두 0")
        void total_emptyRows_allZero() {
            when(repository.countNodeMeasures(any())).thenReturn(0L);
            when(repository.findPlanRows(any())).thenReturn(List.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, PeriodType.MONTHLY));

            assertThat(result.getTotal().getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    // ── 월별/분기별 변환 테스트 ──────────────────────────────────────────────

    @Nested
    @DisplayName("기간 구분 (MONTHLY / QUARTERLY)")
    class PeriodTest {

        private CostStructureAccountRowResponse singleRow() {
            // Jan=10, Feb=20, Mar=30 → Q1=60
            // Apr=40, May=50, Jun=60 → Q2=150
            // Jul=70, Aug=80, Sep=90 → Q3=240
            // Oct=100, Nov=110, Dec=120 → Q4=330
            CostStructureItemResponse item = itemOf("M-001", "AC001",
                    bd(10), bd(20), bd(30),
                    bd(40), bd(50), bd(60),
                    bd(70), bd(80), bd(90),
                    bd(100), bd(110), bd(120));
            return accountRowOf("AC001", "지급수수료", List.of(item));
        }

        @Test
        @DisplayName("MONTHLY: Jan~Dec 필드가 채워지고 Q1~Q4는 null")
        void monthly_hasMonthlyFields() {
            when(repository.countNodeMeasures(any())).thenReturn(1L);
            when(repository.findPlanRows(any())).thenReturn(List.of(singleRow()));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, PeriodType.MONTHLY));

            CostStructureItemResponse item = result.getRows().get(0).getItems().get(0);
            assertThat(item.getAmountJan()).isEqualByComparingTo(bd(10));
            assertThat(item.getAmountDec()).isEqualByComparingTo(bd(120));
            assertThat(item.getAmountQ1()).isNull();
            assertThat(item.getAmountQ4()).isNull();
        }

        @Test
        @DisplayName("QUARTERLY: Q1~Q4 필드가 채워지고 Jan~Dec는 null")
        void quarterly_hasQuarterlyFields() {
            when(repository.countNodeMeasures(any())).thenReturn(1L);
            when(repository.findPlanRows(any())).thenReturn(List.of(singleRow()));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, PeriodType.QUARTERLY));

            CostStructureItemResponse item = result.getRows().get(0).getItems().get(0);
            assertThat(item.getAmountJan()).isNull();
            assertThat(item.getAmountDec()).isNull();
            assertThat(item.getAmountQ1()).isEqualByComparingTo(bd(60)); // 10+20+30
            assertThat(item.getAmountQ2()).isEqualByComparingTo(bd(150)); // 40+50+60
            assertThat(item.getAmountQ3()).isEqualByComparingTo(bd(240)); // 70+80+90
            assertThat(item.getAmountQ4()).isEqualByComparingTo(bd(330)); // 100+110+120
        }

        @Test
        @DisplayName("QUARTERLY: AccountRow 소계도 분기별로 집계")
        void quarterly_accountRowSubtotalIsQuarterly() {
            when(repository.countNodeMeasures(any())).thenReturn(1L);
            when(repository.findPlanRows(any())).thenReturn(List.of(singleRow()));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, PeriodType.QUARTERLY));

            CostStructureAccountRowResponse row = result.getRows().get(0);
            assertThat(row.getAmountJan()).isNull();
            assertThat(row.getAmountQ1()).isEqualByComparingTo(bd(60));
            assertThat(row.getAmountQ2()).isEqualByComparingTo(bd(150));
        }

        @Test
        @DisplayName("QUARTERLY: total도 분기별로 집계, 기타KPI 제외")
        void quarterly_totalIsQuarterly_excludesEtc() {
            CostStructureItemResponse item = itemOf("M-001", "AC001",
                    bd(10), bd(20), bd(30), bd(0), bd(0), bd(0),
                    bd(0), bd(0), bd(0), bd(0), bd(0), bd(0));
            CostStructureAccountRowResponse row = accountRowOf("AC001", "지급수수료", List.of(item));

            when(repository.countNodeMeasures(any())).thenReturn(1L);
            when(repository.findPlanRows(any())).thenReturn(List.of(row));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, PeriodType.QUARTERLY));

            // total Q1 = 10+20+30 = 60, Jan~Dec = null
            assertThat(result.getTotal().getAmountQ1()).isEqualByComparingTo(bd(60));
            assertThat(result.getTotal().getAmountJan()).isNull();
        }

        @Test
        @DisplayName("period null → MONTHLY 기본 처리 (Jan~Dec 채워짐)")
        void nullPeriod_defaultsToMonthly() {
            when(repository.countNodeMeasures(any())).thenReturn(1L);
            when(repository.findPlanRows(any())).thenReturn(List.of(singleRow()));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, null));

            CostStructureItemResponse item = result.getRows().get(0).getItems().get(0);
            assertThat(item.getAmountJan()).isEqualByComparingTo(bd(10));
            assertThat(item.getAmountQ1()).isNull();
        }
    }

    // ── totalElements 테스트 ─────────────────────────────────────────────────

    @Nested
    @DisplayName("totalElements")
    class TotalElementsTest {

        @Test
        @DisplayName("countNodeMeasures 결과가 totalElements로 반환")
        void totalElements_fromCount() {
            when(repository.countNodeMeasures(any())).thenReturn(42L);
            when(repository.findPlanRows(any())).thenReturn(List.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN, null));

            assertThat(result.getTotalElements()).isEqualTo(42L);
        }
    }
}
