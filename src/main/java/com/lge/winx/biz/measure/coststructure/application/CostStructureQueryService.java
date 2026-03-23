package com.lge.winx.biz.measure.coststructure.application;

import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccount1RowResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureQueryUseCase;
import com.lge.winx.biz.measure.coststructure.domain.CostStructureMeasureData;
import com.lge.winx.biz.measure.coststructure.application.helper.AccountInfoEnrichHelper;
import com.lge.winx.biz.measure.coststructure.application.helper.ExchangeRateMapHelper;
import com.lge.winx.biz.measure.coststructure.domain.ExchangeRateByMonth;
import com.lge.winx.biz.measure.coststructure.domain.MonthlyAmounts;
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CostStructureQueryService implements CostStructureQueryUseCase {

    private final CostStructureQuerydslRepository costStructureQuerydslRepository;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final ExchangeRateMapHelper exchangeRateMapHelper;
    private final AccountInfoEnrichHelper accountInfoEnrichHelper;

    @Override
    public CostStructureResponse getCostStructure(CostStructureSearchRequest request) {
        List<Long> initiativeIds = initiativeContextQueryPort.findInitiativeIdsByNode(
                request.getBusinessId(),
                request.getModuleId(),
                request.getWorkstreamId(),
                request.getProjectId(),
                request.getInitiativeId());

        if (initiativeIds != null && initiativeIds.isEmpty()) {
            return CostStructureResponse.builder().rows(List.of()).build();
        }

        DisplayType effectiveDisplayType = request.getDisplayType() != null
                ? request.getDisplayType()
                : DisplayType.PLAN;

        // 1. raw 데이터 조회 (환율 미적용, 집계 없음, account1 정보 미포함)
        List<CostStructureMeasureData> measureDataList = resolveRows(request, initiativeIds);

        // 2. MeasureAccount 테이블 조회하여 account2Name, account1Code, account1Name enrichment
        List<CostStructureMeasureData> enrichedList = accountInfoEnrichHelper.enrich(measureDataList, request.getLang());

        // 3. 고유 currencyCode 추출 (KRW 제외하여 환율 조회 대상 식별)
        Set<String> foreignCurrencies = enrichedList.stream()
                .map(CostStructureMeasureData::getCurrencyCode)
                .filter(c -> c != null && !CurrencyCode.KRW.getCode().equalsIgnoreCase(c))
                .collect(Collectors.toSet());

        // 4. currency별 환율 조회 → Map<currencyCode, ExchangeRateByMonth> 구성
        Map<String, ExchangeRateByMonth> exchangeRateMap = exchangeRateMapHelper.build(
                request.getBusinessId(), request.getYear(), foreignCurrencies);

        // 5. 각 CostStructureMeasureData에 환율 적용
        List<CostStructureMeasureData> convertedList = enrichedList.stream()
                .map(data -> data.applyExchangeRate(exchangeRateMap))
                .toList();

        // 6. 데이터 분리: AC0051(Non-Operating) vs 나머지
        List<CostStructureMeasureData> regularData = convertedList.stream()
                .filter(d -> !"AC0051".equals(d.getAccount2Code()))
                .toList();
        List<CostStructureMeasureData> ac0051Data = convertedList.stream()
                .filter(d -> "AC0051".equals(d.getAccount2Code()))
                .toList();

        // 7. 일반 flat 리스트 구성 (AC0051 제외)
        List<CostStructureAccount1RowResponse> regularRows = buildFlatRows(regularData, effectiveDisplayType);

        // 8. Operating Income: AC0051 제외 account2 합산
        List<CostStructureAccount1RowResponse> regularAccount2Rows = getAccount2Rows(regularRows);
        CostStructureAccount1RowResponse operatingIncomeRow =
                buildNamedSummaryRow("Operating Income", regularAccount2Rows, effectiveDisplayType);

        // 9. Non-Operating 섹션: 다른 account와 동일하게 부모-자식 구조로 flat 리스트 구성
        List<CostStructureAccount1RowResponse> nonOpRows =
                ac0051Data.isEmpty() ? List.of() : buildFlatRows(ac0051Data, effectiveDisplayType);

        // 10. Ordinary Profit: Operating Income + Non-Operating 합산
        List<CostStructureAccount1RowResponse> nonOpAccount2Rows = getAccount2Rows(nonOpRows);
        List<CostStructureAccount1RowResponse> allAccount2Rows = new ArrayList<>(regularAccount2Rows);
        allAccount2Rows.addAll(nonOpAccount2Rows);
        CostStructureAccount1RowResponse ordinaryProfitRow =
                buildNamedSummaryRow("Ordinary Profit", allAccount2Rows, effectiveDisplayType);

        // 조립: [일반 rows → Operating Income → Non-Operating rows → Ordinary Profit]
        List<CostStructureAccount1RowResponse> allRows = new ArrayList<>(regularRows.size() + nonOpRows.size() + 2);
        allRows.addAll(regularRows);
        allRows.add(operatingIncomeRow);
        allRows.addAll(nonOpRows);
        allRows.add(ordinaryProfitRow);

        return CostStructureResponse.builder()
                .rows(allRows)
                .build();
    }

    // ── flat 리스트 구성: account1 헤더 행 + account2 행 순서로 나열 ──────

    /**
     * CostStructureMeasureData 목록을 account1 → account2 순으로 그룹핑하여
     * [account1 소계 행, account2 소계 행(items 포함), account2 소계 행, ...] 형태의 flat 리스트로 반환한다.
     */
    private List<CostStructureAccount1RowResponse> buildFlatRows(
            List<CostStructureMeasureData> dataList, DisplayType displayType) {

        Map<String, List<CostStructureMeasureData>> byAccount1 = new LinkedHashMap<>();
        for (CostStructureMeasureData data : dataList) {
            String key = data.getAccount1Code() != null ? data.getAccount1Code() : data.getAccount2Code();
            byAccount1.computeIfAbsent(key, k -> new ArrayList<>()).add(data);
        }

        List<CostStructureAccount1RowResponse> result = new ArrayList<>();

        for (Map.Entry<String, List<CostStructureMeasureData>> entry : byAccount1.entrySet()) {
            List<CostStructureMeasureData> account1Group = entry.getValue();

            CostStructureMeasureData first = account1Group.get(0);
            String account1Code = first.getAccount1Code() != null
                    ? first.getAccount1Code() : first.getAccount2Code();
            String account1Name = first.getAccount1Name() != null
                    ? first.getAccount1Name() : first.getAccount2Name();

            List<CostStructureAccount1RowResponse> account2Rows =
                    buildAccount2Rows(account1Group, displayType);

            CostStructureAccount1RowResponse.CostStructureAccount1RowResponseBuilder account1Builder =
                    CostStructureAccount1RowResponse.builder()
                            .account1Code(account1Code)
                            .account1Name(account1Name)
                            .account2Code("")
                            .account2Name("");

            applyAccount1Subtotal(account1Builder, account2Rows, displayType);
            result.add(account1Builder.build());
            result.addAll(account2Rows);
        }

        return result;
    }

    /**
     * account1 그룹 내 데이터를 account2 기준으로 그룹핑하고 소계를 계산한다.
     */
    private List<CostStructureAccount1RowResponse> buildAccount2Rows(
            List<CostStructureMeasureData> account1Group, DisplayType displayType) {

        Map<String, List<CostStructureMeasureData>> byAccount2 = new LinkedHashMap<>();
        for (CostStructureMeasureData data : account1Group) {
            String key = data.getAccount2Code() != null ? data.getAccount2Code() : "";
            byAccount2.computeIfAbsent(key, k -> new ArrayList<>()).add(data);
        }

        List<CostStructureAccount1RowResponse> account2Rows = new ArrayList<>();

        for (Map.Entry<String, List<CostStructureMeasureData>> entry : byAccount2.entrySet()) {
            List<CostStructureMeasureData> group = entry.getValue();
            CostStructureMeasureData firstItem = group.get(0);

            CostStructureAccount1RowResponse.CostStructureAccount1RowResponseBuilder rowBuilder =
                    CostStructureAccount1RowResponse.builder()
                            .account1Code("")
                            .account1Name("")
                            .account2Code(firstItem.getAccount2Code())
                            .account2Name(firstItem.getAccount2Name());

            applyAccount2Subtotal(rowBuilder, group, displayType);
            account2Rows.add(rowBuilder.build());
        }

        return account2Rows;
    }

    /**
     * account2 소계를 CostStructureMeasureData 기준으로 계산하여 builder에 세팅한다.
     */
    private void applyAccount2Subtotal(
            CostStructureAccount1RowResponse.CostStructureAccount1RowResponseBuilder builder,
            List<CostStructureMeasureData> dataList, DisplayType displayType) {

        if (displayType == DisplayType.BOTH) {
            MonthlyAmounts planSubtotal = sumAmounts(dataList, true);
            MonthlyAmounts actfcSubtotal = sumAmounts(dataList, false);
            builder
                    .totalAmountPlan(planSubtotal.total()).totalAmountActfc(actfcSubtotal.total())
                    .amountJanPlan(planSubtotal.jan()).amountJanActfc(actfcSubtotal.jan())
                    .amountFebPlan(planSubtotal.feb()).amountFebActfc(actfcSubtotal.feb())
                    .amountMarPlan(planSubtotal.mar()).amountMarActfc(actfcSubtotal.mar())
                    .amountAprPlan(planSubtotal.apr()).amountAprActfc(actfcSubtotal.apr())
                    .amountMayPlan(planSubtotal.may()).amountMayActfc(actfcSubtotal.may())
                    .amountJunPlan(planSubtotal.jun()).amountJunActfc(actfcSubtotal.jun())
                    .amountJulPlan(planSubtotal.jul()).amountJulActfc(actfcSubtotal.jul())
                    .amountAugPlan(planSubtotal.aug()).amountAugActfc(actfcSubtotal.aug())
                    .amountSepPlan(planSubtotal.sep()).amountSepActfc(actfcSubtotal.sep())
                    .amountOctPlan(planSubtotal.oct()).amountOctActfc(actfcSubtotal.oct())
                    .amountNovPlan(planSubtotal.nov()).amountNovActfc(actfcSubtotal.nov())
                    .amountDecPlan(planSubtotal.dec()).amountDecActfc(actfcSubtotal.dec());
        } else {
            MonthlyAmounts subtotal = sumAmounts(dataList, displayType == DisplayType.PLAN);
            builder
                    .totalAmount(subtotal.total())
                    .amountJan(subtotal.jan()).amountFeb(subtotal.feb())
                    .amountMar(subtotal.mar()).amountApr(subtotal.apr())
                    .amountMay(subtotal.may()).amountJun(subtotal.jun())
                    .amountJul(subtotal.jul()).amountAug(subtotal.aug())
                    .amountSep(subtotal.sep()).amountOct(subtotal.oct())
                    .amountNov(subtotal.nov()).amountDec(subtotal.dec());
        }
    }

    private MonthlyAmounts sumAmounts(List<CostStructureMeasureData> dataList, boolean isPlan) {
        return new MonthlyAmounts(
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().total() : d.getActfcAmounts().total()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().jan()   : d.getActfcAmounts().jan()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().feb()   : d.getActfcAmounts().feb()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().mar()   : d.getActfcAmounts().mar()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().apr()   : d.getActfcAmounts().apr()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().may()   : d.getActfcAmounts().may()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().jun()   : d.getActfcAmounts().jun()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().jul()   : d.getActfcAmounts().jul()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().aug()   : d.getActfcAmounts().aug()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().sep()   : d.getActfcAmounts().sep()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().oct()   : d.getActfcAmounts().oct()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().nov()   : d.getActfcAmounts().nov()),
                sumBd(dataList, d -> isPlan ? d.getPlanAmounts().dec()   : d.getActfcAmounts().dec())
        );
    }

    /**
     * account1 소계를 하위 account2Rows 기준으로 계산하여 builder에 세팅한다.
     */
    private void applyAccount1Subtotal(
            CostStructureAccount1RowResponse.CostStructureAccount1RowResponseBuilder builder,
            List<CostStructureAccount1RowResponse> account2Rows, DisplayType displayType) {

        if (displayType == DisplayType.BOTH) {
            MonthlyAmounts planTotal = sumFromAccount2Rows(account2Rows, true);
            MonthlyAmounts actfcTotal = sumFromAccount2Rows(account2Rows, false);
            builder
                    .totalAmountPlan(planTotal.total()).totalAmountActfc(actfcTotal.total())
                    .amountJanPlan(planTotal.jan()).amountJanActfc(actfcTotal.jan())
                    .amountFebPlan(planTotal.feb()).amountFebActfc(actfcTotal.feb())
                    .amountMarPlan(planTotal.mar()).amountMarActfc(actfcTotal.mar())
                    .amountAprPlan(planTotal.apr()).amountAprActfc(actfcTotal.apr())
                    .amountMayPlan(planTotal.may()).amountMayActfc(actfcTotal.may())
                    .amountJunPlan(planTotal.jun()).amountJunActfc(actfcTotal.jun())
                    .amountJulPlan(planTotal.jul()).amountJulActfc(actfcTotal.jul())
                    .amountAugPlan(planTotal.aug()).amountAugActfc(actfcTotal.aug())
                    .amountSepPlan(planTotal.sep()).amountSepActfc(actfcTotal.sep())
                    .amountOctPlan(planTotal.oct()).amountOctActfc(actfcTotal.oct())
                    .amountNovPlan(planTotal.nov()).amountNovActfc(actfcTotal.nov())
                    .amountDecPlan(planTotal.dec()).amountDecActfc(actfcTotal.dec());
        } else {
            boolean isPlan = displayType == DisplayType.PLAN;
            MonthlyAmounts total = sumFromAccount2Rows(account2Rows, isPlan);
            builder
                    .totalAmount(total.total())
                    .amountJan(total.jan()).amountFeb(total.feb())
                    .amountMar(total.mar()).amountApr(total.apr())
                    .amountMay(total.may()).amountJun(total.jun())
                    .amountJul(total.jul()).amountAug(total.aug())
                    .amountSep(total.sep()).amountOct(total.oct())
                    .amountNov(total.nov()).amountDec(total.dec());
        }
    }

    /**
     * account2Rows의 소계 필드를 합산하여 MonthlyAmounts로 반환한다.
     * isPlan=true → Plan 필드 합산, isPlan=false → ActFc 필드 합산
     */
    private MonthlyAmounts sumFromAccount2Rows(
            List<CostStructureAccount1RowResponse> account2Rows, boolean isPlan) {

        if (isPlan) {
            return new MonthlyAmounts(
                    sumBd(account2Rows, r -> coalesce(r.getTotalAmountPlan(), r.getTotalAmount())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountJanPlan(), r.getAmountJan())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountFebPlan(), r.getAmountFeb())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountMarPlan(), r.getAmountMar())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountAprPlan(), r.getAmountApr())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountMayPlan(), r.getAmountMay())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountJunPlan(), r.getAmountJun())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountJulPlan(), r.getAmountJul())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountAugPlan(), r.getAmountAug())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountSepPlan(), r.getAmountSep())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountOctPlan(), r.getAmountOct())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountNovPlan(), r.getAmountNov())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountDecPlan(), r.getAmountDec()))
            );
        } else {
            return new MonthlyAmounts(
                    sumBd(account2Rows, r -> coalesce(r.getTotalAmountActfc(), r.getTotalAmount())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountJanActfc(), r.getAmountJan())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountFebActfc(), r.getAmountFeb())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountMarActfc(), r.getAmountMar())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountAprActfc(), r.getAmountApr())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountMayActfc(), r.getAmountMay())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountJunActfc(), r.getAmountJun())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountJulActfc(), r.getAmountJul())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountAugActfc(), r.getAmountAug())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountSepActfc(), r.getAmountSep())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountOctActfc(), r.getAmountOct())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountNovActfc(), r.getAmountNov())),
                    sumBd(account2Rows, r -> coalesce(r.getAmountDecActfc(), r.getAmountDec()))
            );
        }
    }

    // ── 합계 행 헬퍼 ─────────────────────────────────────────────────────

    /** account2Code가 있는 행(account2 행)만 추출한다. */
    private List<CostStructureAccount1RowResponse> getAccount2Rows(
            List<CostStructureAccount1RowResponse> flatRows) {
        return flatRows.stream()
                .filter(r -> r.getAccount2Code() != null && !r.getAccount2Code().isBlank())
                .toList();
    }

    /** 지정한 이름으로 account2 행 목록을 합산한 요약 행을 생성한다. */
    private CostStructureAccount1RowResponse buildNamedSummaryRow(
            String name, List<CostStructureAccount1RowResponse> account2Rows, DisplayType displayType) {

        CostStructureAccount1RowResponse.CostStructureAccount1RowResponseBuilder builder =
                CostStructureAccount1RowResponse.builder()
                        .account1Code("")
                        .account1Name(name)
                        .account2Code("")
                        .account2Name("");

        applyAccount1Subtotal(builder, account2Rows, displayType);
        return builder.build();
    }

    // ── resolveRows ──────────────────────────────────────────────────────

    private List<CostStructureMeasureData> resolveRows(CostStructureSearchRequest request,
            List<Long> initiativeIds) {
        DisplayType displayType = request.getDisplayType();
        if (displayType == null) {
            displayType = DisplayType.PLAN;
        }
        return switch (displayType) {
            case PLAN -> costStructureQuerydslRepository.findPlanRows(request, initiativeIds);
            case ACTFC -> costStructureQuerydslRepository.findActFcRows(request, initiativeIds);
            case BOTH -> costStructureQuerydslRepository.findBothRows(request, initiativeIds);
        };
    }

    // ── 헬퍼 ────────────────────────────────────────────────────────────

    private <T> BigDecimal sumBd(List<T> list, Function<T, BigDecimal> getter) {
        return list.stream()
                .map(getter)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal coalesce(BigDecimal first, BigDecimal second) {
        return first != null ? first : second;
    }
}
