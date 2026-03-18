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
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import java.math.BigDecimal;
import java.util.List;

import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.application.ExchangeRateQueryService;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;

@Slf4j
@ExtendWith(MockitoExtension.class)
@DisplayName("CostStructureAccountQueryService 테스트")
class CostStructureAccountQueryServiceTest {

    @Mock
    private CostStructureQuerydslRepository repository;

    @Mock
    private InitiativeContextQueryPort initiativeContextQueryPort;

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

    private CostStructureAccountItemResponse planItemOf(String measureId, String measureName,
            BigDecimal monthly) {
        BigDecimal total = monthly.multiply(BigDecimal.valueOf(12));
        return CostStructureAccountItemResponse.builder()
                .measureId(measureId)
                .measureName(measureName)
                .totalAmount(total)
                .amountJan(monthly).amountFeb(monthly).amountMar(monthly)
                .amountApr(monthly).amountMay(monthly).amountJun(monthly)
                .amountJul(monthly).amountAug(monthly).amountSep(monthly)
                .amountOct(monthly).amountNov(monthly).amountDec(monthly)
                .build();
    }

    private CostStructureAccountItemResponse bothItemOf(String measureId, String measureName,
            BigDecimal planMonthly, BigDecimal actfcMonthly) {
        return CostStructureAccountItemResponse.builder()
                .measureId(measureId)
                .measureName(measureName)
                .totalAmountPlan(planMonthly.multiply(BigDecimal.valueOf(12)))
                .totalAmountActfc(actfcMonthly.multiply(BigDecimal.valueOf(12)))
                .amountJanPlan(planMonthly).amountJanActfc(actfcMonthly)
                .build();
    }

    private BigDecimal bd(double v) {
        return BigDecimal.valueOf(v);
    }

    // ── Initiative 필터 테스트 ────────────────────────────────────────────────

    @Nested
    @DisplayName("Initiative 필터")
    class InitiativeFilterTest {

        @Test
        @DisplayName("initiativeIds null 반환 → 전체 조회 (필터 없음)")
        void nullInitiativeIds_callsRepositoryWithNull() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.findAccountItems(any(), eq(null)))
                    .thenReturn(CostStructureAccountResponse.builder().totalCount(0L).items(List.of()).build());

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            verify(repository).findAccountItems(any(), eq(null));
            assertThat(result.getItems()).isEmpty();
        }

        @Test
        @DisplayName("initiativeIds 빈 리스트 반환 → repository 호출 없이 빈 응답")
        void emptyInitiativeIds_returnsEmptyWithoutRepository() {
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(List.of());

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            verify(repository, never()).findAccountItems(any(), any());
            assertThat(result.getTotalCount()).isZero();
            assertThat(result.getItems()).isEmpty();
        }

        @Test
        @DisplayName("initiativeIds 존재 → 해당 initiative 기준으로 조회")
        void withInitiativeIds_passesIdsToRepository() {
            List<Long> initiativeIds = List.of(1L, 2L);
            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(initiativeIds);
            when(repository.findAccountItems(any(), eq(initiativeIds)))
                    .thenReturn(CostStructureAccountResponse.builder().totalCount(0L).items(List.of()).build());

            service.getCostStructureByAccount(requestOf("AC001", DisplayType.PLAN));

            verify(repository).findAccountItems(any(), eq(initiativeIds));
        }
    }

    // ── 응답값 전달 테스트 ───────────────────────────────────────────────────

    @Nested
    @DisplayName("응답값 전달")
    class ResponsePassThroughTest {

        @Test
        @DisplayName("repository 결과를 그대로 반환")
        void returnsRepositoryResult() {
            CostStructureAccountItemResponse item = planItemOf("M-001", "원가절감 Measure", bd(10));
            CostStructureAccountResponse repoResult = CostStructureAccountResponse.builder()
                    .totalCount(1L)
                    .items(List.of(item))
                    .build();

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.findAccountItems(any(), any())).thenReturn(repoResult);

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.PLAN));

            assertThat(result.getTotalCount()).isEqualTo(1L);
            assertThat(result.getItems()).hasSize(1);
            assertThat(result.getItems().get(0).getMeasureId()).isEqualTo("M-001");
            assertThat(result.getItems().get(0).getMeasureName()).isEqualTo("원가절감 Measure");
            assertThat(result.getItems().get(0).getTotalAmount()).isEqualByComparingTo(bd(120));
        }

        @Test
        @DisplayName("BOTH - Plan/Actfc 필드 응답 확인")
        void both_returnsPlanAndActfcFields() {
            CostStructureAccountItemResponse item = bothItemOf("M-001", "공정 개선", bd(10), bd(20));
            CostStructureAccountResponse repoResult = CostStructureAccountResponse.builder()
                    .totalCount(1L)
                    .items(List.of(item))
                    .build();

            when(initiativeContextQueryPort.findInitiativeIdsByNode(any(), any(), any(), any(), any()))
                    .thenReturn(null);
            when(repository.findAccountItems(any(), any())).thenReturn(repoResult);

            CostStructureAccountResponse result = service.getCostStructureByAccount(
                    requestOf("AC001", DisplayType.BOTH));

            CostStructureAccountItemResponse resultItem = result.getItems().get(0);
            assertThat(resultItem.getTotalAmountPlan()).isEqualByComparingTo(bd(120));
            assertThat(resultItem.getTotalAmountActfc()).isEqualByComparingTo(bd(240));
            assertThat(resultItem.getTotalAmount()).isNull();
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
            when(repository.findAccountItems(any(), any()))
                    .thenReturn(CostStructureAccountResponse.builder().totalCount(0L).items(List.of()).build());

            service.getCostStructureByAccount(req);

            verify(initiativeContextQueryPort).findInitiativeIdsByNode(1L, 10L, 20L, 30L, 40L);
        }
    }



}
