package com.lge.winx.biz.measure.coststructure.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureAccountRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountItemResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountResponse;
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
@DisplayName("CostStructureAccountQueryService 테스트")
class CostStructureAccountQueryServiceTest {

    @Mock
    private CostStructureQuerydslRepository repository;

    @Mock
    private InitiativeContextQueryPort initiativeContextQueryPort;

    @Mock
    private ExchangeRateMapHelper exchangeRateMapHelper;

    @InjectMocks
    private CostStructureAccountQueryService service;

    // ── Fixture ──────────────────────────────────────────────────────────────

    private CostStructureAccountRequest requestOf(String accountCode, DisplayType displayType) {
        CostStructureAccountRequest req = new CostStructureAccountRequest();
        req.setAccountCode(accountCode);
        req.setBusinessId(1L);
        req.setYear(2025);
        req.setDisplayType(displayType);
        req.setPage(0);
        req.setSize(10);
        return req;
    }

    /** 월별 동일 금액으로 KRW CostStructureMeasureData 생성 (PLAN 모드) */
    private CostStructureMeasureData krwPlanData(String measureId, String measureName, BigDecimal monthly) {
        return CostStructureMeasureData.builder()
                .measureId(measureId)
                .measureName(measureName)
                .account2Code("AC001")
                .account2Name("테스트 중분류")
                .account1Code("AC00")
                .account1Name("테스트 대분류")
                .currencyCode("KRW")
                .planAmounts(uniformMonthly(monthly))
                .actfcAmounts(MonthlyAmounts.ZERO)
                .build();
    }

    /** 월별 동일 금액으로 외화 CostStructureMeasureData 생성 (PLAN 모드) */
    private CostStructureMeasureData foreignPlanData(String measureId, String measureName,
            String currencyCode, BigDecimal monthly) {
        return CostStructureMeasureData.builder()
                .measureId(measureId)
                .measureName(measureName)
                .account2Code("AC001")
                .account2Name("외화 중분류")
                .account1Code("AC00")
                .account1Name("외화 대분류")
                .currencyCode(currencyCode)
                .planAmounts(uniformMonthly(monthly))
                .actfcAmounts(MonthlyAmounts.ZERO)
                .build();
    }

    /** 모든 월에 동일한 금액을 가진 MonthlyAmounts 생성 (total은 12배) */
    private MonthlyAmounts uniformMonthly(BigDecimal monthly) {
        BigDecimal total = monthly.multiply(BigDecimal.valueOf(12));
        return new MonthlyAmounts(total,
                monthly, monthly, monthly, monthly, monthly, monthly,
                monthly, monthly, monthly, monthly, monthly, monthly);
    }

    /** 12개월 모두 동일한 환율로 구성된 ExchangeRateByMonth 생성 */
    private ExchangeRateByMonth uniformExchangeRateOf(BigDecimal rate) {
        return new ExchangeRateByMonth(rate, rate, rate, rate, rate, rate,
                rate, rate, rate, rate, rate, rate);
    }

    private BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    // ── Initiative 필터 테스트 ────────────────────────────────────────────────

    @Nested
    @DisplayName("Initiative 필터")
    class InitiativeFilterTest {

        @Test
        @DisplayName("initiativeIds null 반환 → countAccountItems를 null로 호출")
        void nullInitiativeIds_callsRepositoryWithNull() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.countAccountItems(any(), eq(null))).thenReturn(0L);

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            verify(repository).countAccountItems(any(), eq(null));
            assertThat(result.getTotalCount()).isZero();
            assertThat(result.getRows()).isEmpty();
        }

        @Test
        @DisplayName("initiativeIds 빈 리스트 반환 → repository 호출 없이 빈 응답")
        void emptyInitiativeIds_returnsEmptyWithoutRepository() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(List.of());

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            verify(repository, never()).countAccountItems(any(), any());
            verify(repository, never()).findAccountItems(any(), any());
            assertThat(result.getTotalCount()).isZero();
            assertThat(result.getRows()).isEmpty();
        }

        @Test
        @DisplayName("initiativeIds 존재 → 해당 initiative 기준으로 조회")
        void withInitiativeIds_passesIdsToRepository() {
            List<Long> initiativeIds = List.of(1L, 2L);
            CostStructureMeasureData data = krwPlanData("M-001", "Measure A", bd(100));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(initiativeIds);
            when(repository.countAccountItems(any(), eq(initiativeIds))).thenReturn(1L);
            when(repository.findAccountItems(any(), eq(initiativeIds))).thenReturn(List.of(data));

            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            service.getCostStructureByAccount(requestOf("AC001", DisplayType.PLAN));

            verify(repository).countAccountItems(any(), eq(initiativeIds));
            verify(repository).findAccountItems(any(), eq(initiativeIds));
        }

        @Test
        @DisplayName("totalCount == 0 → findAccountItems 호출 없이 빈 응답")
        void zeroTotalCount_returnsEmptyWithoutFindItems() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.countAccountItems(any(), eq(null))).thenReturn(0L);

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            verify(repository, never()).findAccountItems(any(), any());
            assertThat(result.getTotalCount()).isZero();
            assertThat(result.getRows()).isEmpty();
        }
    }

    // ── KRW 단일 통화 테스트 ─────────────────────────────────────────────────

    @Nested
    @DisplayName("KRW 단일 통화")
    class KrwOnlyTest {

        @Test
        @DisplayName("KRW 통화만 있을 경우 금액 그대로 반환")
        void krwOnly_amountPreserved() {
            CostStructureMeasureData data = krwPlanData("M-001", "원가절감 Measure", bd(100));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.countAccountItems(any(), any())).thenReturn(1L);
            when(repository.findAccountItems(any(), any())).thenReturn(List.of(data));

            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            assertThat(result.getTotalCount()).isEqualTo(1L);
            assertThat(result.getRows()).hasSize(1);

            CostStructureAccountItemResponse item = result.getRows().get(0);
            assertThat(item.getMeasureId()).isEqualTo("M-001");
            assertThat(item.getMeasureName()).isEqualTo("원가절감 Measure");
            // KRW: 환율 적용 없이 원본 금액 그대로 (total = 100 * 12 = 1200)
            assertThat(item.getTotalAmount()).isEqualByComparingTo(bd(1200));
            assertThat(item.getAmountJan()).isEqualByComparingTo(bd(100));
        }

        @Test
        @DisplayName("KRW 통화 BOTH 모드 - Plan/Actfc 모두 원본 금액 유지")
        void krwOnly_both_planAndActfcPreserved() {
            CostStructureMeasureData data = CostStructureMeasureData.builder()
                    .measureId("M-001")
                    .measureName("공정 개선")
                    .account2Code("AC001")
                    .account2Name("중분류")
                    .account1Code("AC00")
                    .account1Name("대분류")
                    .currencyCode("KRW")
                    .planAmounts(uniformMonthly(bd(100)))
                    .actfcAmounts(uniformMonthly(bd(200)))
                    .build();

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.countAccountItems(any(), any())).thenReturn(1L);
            when(repository.findAccountItems(any(), any())).thenReturn(List.of(data));

            when(exchangeRateMapHelper.build(any(), any(), any())).thenReturn(Map.of());

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.BOTH));

            CostStructureAccountItemResponse item = result.getRows().get(0);
            assertThat(item.getTotalAmountPlan()).isEqualByComparingTo(bd(1200));
            assertThat(item.getTotalAmountActfc()).isEqualByComparingTo(bd(2400));
            assertThat(item.getTotalAmount()).isNull(); // BOTH 모드에서 단일 totalAmount는 null
        }
    }

    // ── USD 환율 변환 테스트 ──────────────────────────────────────────────────

    @Nested
    @DisplayName("USD 환율 변환")
    class UsdExchangeRateTest {

        @Test
        @DisplayName("USD 통화 PLAN 모드 - 환율 조회 후 금액에 환율 적용")
        void usdPlan_appliesExchangeRate() {
            // USD 100/month, 환율 1300 → KRW 130,000/month, total = 1,560,000
            CostStructureMeasureData data = foreignPlanData("M-001", "USD Measure", "USD", bd(100));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.countAccountItems(any(), any())).thenReturn(1L);
            when(repository.findAccountItems(any(), any())).thenReturn(List.of(data));

            when(exchangeRateMapHelper.build(any(), any(), any()))
                    .thenReturn(Map.of("USD", uniformExchangeRateOf(bd(1300))));

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            verify(exchangeRateMapHelper).build(any(), any(), any());

            CostStructureAccountItemResponse item = result.getRows().get(0);
            assertThat(item.getAmountJan()).isEqualByComparingTo(bd(130000));
            assertThat(item.getTotalAmount()).isEqualByComparingTo(bd(1560000));
        }

        @Test
        @DisplayName("USD 통화 ACTFC 모드 - 환율 조회 후 actfc 금액에 환율 적용")
        void usdActfc_appliesExchangeRate() {
            CostStructureMeasureData data = CostStructureMeasureData.builder()
                    .measureId("M-001")
                    .measureName("USD ActFc Measure")
                    .account2Code("AC001")
                    .account2Name("중분류")
                    .account1Code("AC00")
                    .account1Name("대분류")
                    .currencyCode("USD")
                    .planAmounts(MonthlyAmounts.ZERO)
                    .actfcAmounts(uniformMonthly(bd(50)))
                    .build();

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.countAccountItems(any(), any())).thenReturn(1L);
            when(repository.findAccountItems(any(), any())).thenReturn(List.of(data));

            when(exchangeRateMapHelper.build(any(), any(), any()))
                    .thenReturn(Map.of("USD", uniformExchangeRateOf(bd(1400))));

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.ACTFC));

            CostStructureAccountItemResponse item = result.getRows().get(0);
            assertThat(item.getAmountJan()).isEqualByComparingTo(bd(70000));
            assertThat(item.getTotalAmount()).isEqualByComparingTo(bd(840000));
        }

        @Test
        @DisplayName("USD 통화 BOTH 모드 - Plan/Actfc 모두 환율 적용")
        void usdBoth_appliesExchangeRateToBothPlanAndActfc() {
            CostStructureMeasureData data = CostStructureMeasureData.builder()
                    .measureId("M-001")
                    .measureName("USD Both Measure")
                    .account2Code("AC001")
                    .account2Name("중분류")
                    .account1Code("AC00")
                    .account1Name("대분류")
                    .currencyCode("USD")
                    .planAmounts(uniformMonthly(bd(100)))
                    .actfcAmounts(uniformMonthly(bd(200)))
                    .build();

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.countAccountItems(any(), any())).thenReturn(1L);
            when(repository.findAccountItems(any(), any())).thenReturn(List.of(data));

            when(exchangeRateMapHelper.build(any(), any(), any()))
                    .thenReturn(Map.of("USD", uniformExchangeRateOf(bd(1000))));

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.BOTH));

            // exchangeRateMapHelper.build는 1회만 호출 (동일 currency 중복 조회 없음)
            verify(exchangeRateMapHelper).build(any(), any(), any());

            CostStructureAccountItemResponse item = result.getRows().get(0);
            assertThat(item.getAmountJanPlan()).isEqualByComparingTo(bd(100000));
            assertThat(item.getAmountJanActfc()).isEqualByComparingTo(bd(200000));
            assertThat(item.getTotalAmountPlan()).isEqualByComparingTo(bd(1200000));
            assertThat(item.getTotalAmountActfc()).isEqualByComparingTo(bd(2400000));
        }

        @Test
        @DisplayName("KRW + USD 혼재 - KRW는 원본 금액 유지, USD는 환율 적용")
        void mixedCurrencies_krwPreservedUsdConverted() {
            CostStructureMeasureData krwData = krwPlanData("M-001", "KRW Measure", bd(100));
            CostStructureMeasureData usdData = foreignPlanData("M-002", "USD Measure", "USD", bd(10));

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.countAccountItems(any(), any())).thenReturn(2L);
            when(repository.findAccountItems(any(), any())).thenReturn(List.of(krwData, usdData));

            when(exchangeRateMapHelper.build(any(), any(), any()))
                    .thenReturn(Map.of("USD", uniformExchangeRateOf(bd(1300))));

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            // exchangeRateMapHelper.build는 1회 호출
            verify(exchangeRateMapHelper).build(any(), any(), any());

            assertThat(result.getTotalCount()).isEqualTo(2L);
            assertThat(result.getRows()).hasSize(2);

            CostStructureAccountItemResponse krwItem = result.getRows().get(0);
            assertThat(krwItem.getMeasureId()).isEqualTo("M-001");
            // KRW: 환율 적용 없이 원본 그대로
            assertThat(krwItem.getAmountJan()).isEqualByComparingTo(bd(100));

            CostStructureAccountItemResponse usdItem = result.getRows().get(1);
            assertThat(usdItem.getMeasureId()).isEqualTo("M-002");
            // USD: 10 * 1300 = 13000
            assertThat(usdItem.getAmountJan()).isEqualByComparingTo(bd(13000));
        }
    }

    // ── Initiative 노드 파라미터 전달 테스트 ─────────────────────────────────

    @Nested
    @DisplayName("Initiative 노드 파라미터 전달")
    class InitiativeNodeParamTest {

        @Test
        @DisplayName("request의 모든 노드 파라미터가 initiativeContextQueryPort에 전달됨")
        void allNodeParamsPassedToPort() {
            CostStructureAccountRequest req = new CostStructureAccountRequest();
            req.setAccountCode("AC001");
            req.setBusinessId(1L);
            req.setYear(2025);
            req.setModuleId(10L);
            req.setWorkstreamId(20L);
            req.setProjectId(30L);
            req.setInitiativeId(40L);

            when(initiativeContextQueryPort.findInitiativeIdsByNode(1L, 10L, 20L, 30L, 40L))
                    .thenReturn(List.of(100L));
            when(repository.countAccountItems(any(), any())).thenReturn(0L);

            service.getCostStructureByAccount(req);

            verify(initiativeContextQueryPort).findInitiativeIdsByNode(1L, 10L, 20L, 30L, 40L);
        }
    }
}
