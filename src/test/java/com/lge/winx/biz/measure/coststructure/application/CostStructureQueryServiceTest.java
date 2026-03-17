package com.lge.winx.biz.measure.coststructure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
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

    @Mock
    private InitiativeContextQueryPort initiativeContextQueryPort;

    @InjectMocks
    private CostStructureQueryService service;

    // ── Fixture ──────────────────────────────────────────────────────────────

    private CostStructureItemResponse itemOf(String measureId,
            BigDecimal jan, BigDecimal feb, BigDecimal mar,
            BigDecimal apr, BigDecimal may, BigDecimal jun,
            BigDecimal jul, BigDecimal aug, BigDecimal sep,
            BigDecimal oct, BigDecimal nov, BigDecimal dec) {
        BigDecimal total = sum(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        return CostStructureItemResponse.builder()
                .no(1).measureId(measureId).currency("KRW").unit("백만원")
                .totalAmount(total)
                .amountJan(jan).amountFeb(feb).amountMar(mar)
                .amountApr(apr).amountMay(may).amountJun(jun)
                .amountJul(jul).amountAug(aug).amountSep(sep)
                .amountOct(oct).amountNov(nov).amountDec(dec)
                .build();
    }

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
                .totalAmount(sum(jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec))
                .amountJan(jan).amountFeb(feb).amountMar(mar)
                .amountApr(apr).amountMay(may).amountJun(jun)
                .amountJul(jul).amountAug(aug).amountSep(sep)
                .amountOct(oct).amountNov(nov).amountDec(dec)
                .items(items)
                .build();
    }

    /** BOTH용 item fixture: Plan 값과 ActFc 값을 각각 지정 */
    private CostStructureItemResponse bothItemOf(String measureId,
            BigDecimal planMonthly, BigDecimal actfcMonthly) {
        BigDecimal planTotal = planMonthly.multiply(BigDecimal.valueOf(12));
        BigDecimal actfcTotal = actfcMonthly.multiply(BigDecimal.valueOf(12));
        return CostStructureItemResponse.builder()
                .no(1).measureId(measureId)
                .totalAmountPlan(planTotal).totalAmountActfc(actfcTotal)
                .amountJanPlan(planMonthly).amountJanActfc(actfcMonthly)
                .amountFebPlan(planMonthly).amountFebActfc(actfcMonthly)
                .amountMarPlan(planMonthly).amountMarActfc(actfcMonthly)
                .amountAprPlan(planMonthly).amountAprActfc(actfcMonthly)
                .amountMayPlan(planMonthly).amountMayActfc(actfcMonthly)
                .amountJunPlan(planMonthly).amountJunActfc(actfcMonthly)
                .amountJulPlan(planMonthly).amountJulActfc(actfcMonthly)
                .amountAugPlan(planMonthly).amountAugActfc(actfcMonthly)
                .amountSepPlan(planMonthly).amountSepActfc(actfcMonthly)
                .amountOctPlan(planMonthly).amountOctActfc(actfcMonthly)
                .amountNovPlan(planMonthly).amountNovActfc(actfcMonthly)
                .amountDecPlan(planMonthly).amountDecActfc(actfcMonthly)
                .build();
    }

    /** BOTH용 accountRow fixture */
    private CostStructureAccountRowResponse bothAccountRowOf(String accountCode, String accountName,
            List<CostStructureItemResponse> items) {
        BigDecimal planTotal = sumField(items, CostStructureItemResponse::getTotalAmountPlan);
        BigDecimal actfcTotal = sumField(items, CostStructureItemResponse::getTotalAmountActfc);
        return CostStructureAccountRowResponse.builder()
                .accountCode(accountCode).accountName(accountName)
                .totalAmountPlan(planTotal).totalAmountActfc(actfcTotal)
                .amountJanPlan(sumField(items, CostStructureItemResponse::getAmountJanPlan))
                .amountJanActfc(sumField(items, CostStructureItemResponse::getAmountJanActfc))
                .items(items)
                .build();
    }

    private BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    private BigDecimal sum(BigDecimal... values) {
        BigDecimal result = BigDecimal.ZERO;
        for (BigDecimal v : values)
            if (v != null) result = result.add(v);
        return result;
    }

    private BigDecimal sumField(List<CostStructureItemResponse> items,
            java.util.function.Function<CostStructureItemResponse, BigDecimal> fn) {
        return items.stream().map(fn).filter(v -> v != null).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private CostStructureSearchRequest requestOf(DisplayType displayType) {
        CostStructureSearchRequest req = new CostStructureSearchRequest();
        req.setBusinessId(1L);
        req.setYear(2025);
        req.setDisplayType(displayType);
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
                    List.of(itemOf("M-001",
                            bd(10), bd(10), bd(10), bd(10), bd(10), bd(10),
                            bd(10), bd(10), bd(10), bd(10), bd(10), bd(10))));
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any())).thenReturn(null);
            when(repository.findPlanRows(any(), any())).thenReturn(List.of(row));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getRows()).hasSize(1);
            assertThat(result.getRows().get(0).getAccountCode()).isEqualTo("AC001");
        }

        @Test
        @DisplayName("ACTFC → findActFcRows 호출")
        void actfc_callsFindActFcRows() {
            CostStructureAccountRowResponse row = accountRowOf("AC002", "Manufacturing",
                    List.of(itemOf("M-002",
                            bd(20), bd(20), bd(20), bd(20), bd(20), bd(20),
                            bd(20), bd(20), bd(20), bd(20), bd(20), bd(20))));
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any())).thenReturn(null);
            when(repository.findActFcRows(any(), any())).thenReturn(List.of(row));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.ACTFC));

            assertThat(result.getRows()).hasSize(1);
            assertThat(result.getRows().get(0).getAccountCode()).isEqualTo("AC002");
        }

        @Test
        @DisplayName("BOTH → findBothRows 호출, Plan/Actfc 필드로 응답")
        void both_callsFindBothRows() {
            CostStructureAccountRowResponse row1 = bothAccountRowOf("AC001", "지급수수료",
                    List.of(bothItemOf("M-001", bd(10), bd(20))));
            CostStructureAccountRowResponse row2 = bothAccountRowOf("AC002", "Manufacturing",
                    List.of(bothItemOf("M-002", bd(30), bd(40))));
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any())).thenReturn(null);
            when(repository.findBothRows(any(), any())).thenReturn(List.of(row1, row2));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.BOTH));

            assertThat(result.getRows()).hasSize(2);
            assertThat(result.getRows().get(0).getAccountCode()).isEqualTo("AC001");
            // BOTH 응답은 Plan/Actfc 필드 사용, 단일 필드는 null
            assertThat(result.getRows().get(0).getTotalAmountPlan()).isNotNull();
            assertThat(result.getRows().get(0).getTotalAmount()).isNull();
            assertThat(result.getRows().get(0).getTotalAmountPlan()).isNotNull();
            assertThat(result.getRows().get(0).getTotalAmountActfc()).isNotNull();
        }

        @Test
        @DisplayName("displayType null → 기본값 PLAN 처리")
        void nullDisplayType_defaultsToPlan() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any())).thenReturn(null);
            when(repository.findPlanRows(any(), any())).thenReturn(List.of());

            CostStructureResponse result = service.getCostStructure(requestOf(null));

            assertThat(result.getRows()).isEmpty();
        }
    }

    // ── 전체 합계(total) 테스트 ──────────────────────────────────────────────

    @Nested
    @DisplayName("전체 합계")
    class TotalTest {

        @Test
        @DisplayName("월별 항목 합산이 total에 반영")
        void total_sumOfAllItems() {
            CostStructureItemResponse item = itemOf("M-001",
                    bd(10), bd(10), bd(10), bd(10), bd(10), bd(10),
                    bd(10), bd(10), bd(10), bd(10), bd(10), bd(10));
            CostStructureAccountRowResponse row = accountRowOf("AC001", "지급수수료", List.of(item));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any())).thenReturn(null);
            when(repository.findPlanRows(any(), any())).thenReturn(List.of(row));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getTotal().getTotalAmount()).isEqualByComparingTo(bd(120));
            assertThat(result.getTotal().getAmountJan()).isEqualByComparingTo(bd(10));
        }

        @Test
        @DisplayName("rows가 비어있으면 total은 모두 0")
        void total_emptyRows_allZero() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any())).thenReturn(null);
            when(repository.findPlanRows(any(), any())).thenReturn(List.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getTotal().getTotalAmount()).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("BOTH → totalAmountPlan, totalAmountActfc 각각 합산, 단일 필드는 null")
        void both_total_sumsPlanAndActfcSeparately() {
            // plan=10/월, actfc=20/월 → total: plan=120, actfc=240
            CostStructureAccountRowResponse row = bothAccountRowOf("AC001", "지급수수료",
                    List.of(bothItemOf("M-001", bd(10), bd(20))));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any())).thenReturn(null);
            when(repository.findBothRows(any(), any())).thenReturn(List.of(row));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.BOTH));

            assertThat(result.getTotal().getTotalAmountPlan()).isEqualByComparingTo(bd(120));
            assertThat(result.getTotal().getTotalAmountActfc()).isEqualByComparingTo(bd(240));
            assertThat(result.getTotal().getAmountJanPlan()).isEqualByComparingTo(bd(10));
            assertThat(result.getTotal().getAmountJanActfc()).isEqualByComparingTo(bd(20));
            assertThat(result.getTotal().getTotalAmount()).isNull();
            assertThat(result.getTotal().getAmountJan()).isNull();
        }
    }

    // ── Initiative 필터 테스트 ────────────────────────────────────────────────

    @Nested
    @DisplayName("Initiative 필터")
    class InitiativeFilterTest {

        @Test
        @DisplayName("initiativeIds null 반환 → 전체 조회 (필터 없음)")
        void nullInitiativeIds_noFilter() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any())).thenReturn(null);
            when(repository.findPlanRows(any(), any())).thenReturn(List.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getRows()).isEmpty();
        }

        @Test
        @DisplayName("initiativeIds 빈 리스트 반환 → 매칭 없음, 빈 응답")
        void emptyInitiativeIds_returnsEmptyResponse() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(List.of());

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getRows()).isEmpty();
        }

        @Test
        @DisplayName("initiativeIds 존재 → 해당 initiative 데이터 조회")
        void withInitiativeIds_filtersData() {
            CostStructureAccountRowResponse row = accountRowOf("AC001", "지급수수료",
                    List.of(itemOf("M-001",
                            bd(10), bd(10), bd(10), bd(10), bd(10), bd(10),
                            bd(10), bd(10), bd(10), bd(10), bd(10), bd(10))));
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(List.of(1L, 2L));
            when(repository.findPlanRows(any(), any())).thenReturn(List.of(row));

            CostStructureResponse result = service.getCostStructure(requestOf(DisplayType.PLAN));

            assertThat(result.getRows()).hasSize(1);
        }
    }
}