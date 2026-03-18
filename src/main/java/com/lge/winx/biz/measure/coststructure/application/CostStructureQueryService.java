package com.lge.winx.biz.measure.coststructure.application;

import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountRowResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureItemResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureTotalResponse;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureQueryUseCase;
import com.lge.winx.biz.measure.coststructure.domain.CostStructureMeasureData;
import com.lge.winx.biz.measure.coststructure.domain.ExchangeRateByMonth;
import com.lge.winx.biz.measure.coststructure.domain.MonthlyAmounts;
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import com.lge.winx.fx.api.dto.ExchangeRateByYearResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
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
    private final ExchangeRateQueryUseCase exchangeRateQueryService;

    @Override
    public CostStructureResponse getCostStructure(CostStructureSearchRequest request) {
        List<Long> initiativeIds = initiativeContextQueryPort.findInitiativeIdsByNode(
                request.getBusinessId(),
                request.getModuleId(),
                request.getWorkstreamId(),
                request.getProjectId(),
                request.getInitiativeId());

        if (initiativeIds != null && initiativeIds.isEmpty()) {
            return CostStructureResponse.builder().total(null).rows(List.of()).build();
        }

        DisplayType effectiveDisplayType = request.getDisplayType() != null
                ? request.getDisplayType()
                : DisplayType.PLAN;

        // 1. raw 데이터 조회 (환율 미적용, 집계 없음)
        List<CostStructureMeasureData> measureDataList = resolveRows(request, initiativeIds);

        // 2. 고유 currencyCode 추출 (KRW 제외하여 환율 조회 대상 식별)
        Set<String> foreignCurrencies = measureDataList.stream()
                .map(CostStructureMeasureData::getCurrencyCode)
                .filter(c -> c != null && !"KRW".equalsIgnoreCase(c))
                .collect(Collectors.toSet());

        // 3. currency별 환율 조회 → Map<currencyCode, ExchangeRateByMonth> 구성
        Map<String, ExchangeRateByMonth> exchangeRateMap = new LinkedHashMap<>();
        for (String currencyCodeStr : foreignCurrencies) {
            CurrencyCode fromCurrency = CurrencyCode.fromCode(currencyCodeStr);
            if (fromCurrency == null) continue;

            ExchangeRateQueryResponse rateResponse = exchangeRateQueryService.getExchangeRates(
                    ExchangeRateQueryRequest.builder()
                            .nodeBusinessId(request.getBusinessId())
                            .startYear(request.getYear())
                            .endYear(request.getYear())
                            .fromCurrency(fromCurrency)
                            .toCurrency(CurrencyCode.KRW)
                            .build());

            // 해당 연도의 첫 번째 항목 사용
            ExchangeRateByYearResponse byYear = (rateResponse != null
                    && rateResponse.getByYear() != null
                    && !rateResponse.getByYear().isEmpty())
                    ? rateResponse.getByYear().getFirst()
                    : null;

            exchangeRateMap.put(currencyCodeStr.toUpperCase(), ExchangeRateByMonth.from(byYear));
        }

        // 4. 각 CostStructureMeasureData에 환율 적용
        // KRW는 rate=null이므로 MonthlyAmounts.applyRate(null) → 원본 그대로 반환됨
        List<CostStructureMeasureData> convertedList = measureDataList.stream()
                .map(data -> {
                    ExchangeRateByMonth rate = exchangeRateMap.get(
                            data.getCurrencyCode() != null
                                    ? data.getCurrencyCode().toUpperCase()
                                    : "KRW");

                    MonthlyAmounts convertedPlan = data.getPlanAmounts()
                            .applyRate(rate)
                            .withRecalculatedTotal();
                    MonthlyAmounts convertedActfc = data.getActfcAmounts()
                            .applyRate(rate)
                            .withRecalculatedTotal();

                    return CostStructureMeasureData.builder()
                            .measureId(data.getMeasureId())
                            .measureName(data.getMeasureName())
                            .accountCode(data.getAccountCode())
                            .accountName(data.getAccountName())
                            .currencyCode(data.getCurrencyCode())
                            .planAmounts(convertedPlan)
                            .actfcAmounts(convertedActfc)
                            .build();
                })
                .toList();

        // 5. accountCode 기준으로 그룹핑 + 집계 → CostStructureAccountRowResponse 조립
        List<CostStructureAccountRowResponse> rows = buildAccountRows(convertedList, effectiveDisplayType);

        // 6. 전체 합계 계산
        CostStructureTotalResponse total = calcTotal(rows, effectiveDisplayType);

        return CostStructureResponse.builder()
                .total(total)
                .rows(rows)
                .build();
    }

    /**
     * CostStructureMeasureData 리스트를 accountCode 기준으로 그룹핑하고
     * 소계를 계산하여 CostStructureAccountRowResponse 목록으로 조립한다.
     */
    private List<CostStructureAccountRowResponse> buildAccountRows(
            List<CostStructureMeasureData> dataList, DisplayType displayType) {

        // accountCode 순서 유지하며 그룹핑
        Map<String, List<CostStructureMeasureData>> byAccount = new LinkedHashMap<>();
        for (CostStructureMeasureData data : dataList) {
            byAccount.computeIfAbsent(data.getAccountCode(), k -> new ArrayList<>()).add(data);
        }

        List<CostStructureAccountRowResponse> rows = new ArrayList<>();
        int[] no = {1};

        for (Map.Entry<String, List<CostStructureMeasureData>> entry : byAccount.entrySet()) {
            List<CostStructureMeasureData> group = entry.getValue();
            String accountCode = entry.getKey();
            String accountName = group.get(0).getAccountName();

            List<CostStructureItemResponse> items = group.stream()
                    .map(data -> buildItemResponse(no[0]++, data, displayType))
                    .toList();

            CostStructureAccountRowResponse.CostStructureAccountRowResponseBuilder rowBuilder =
                    CostStructureAccountRowResponse.builder()
                            .accountCode(accountCode)
                            .accountName(accountName)
                            .items(items);

            if (displayType == DisplayType.BOTH) {
                // BOTH: Plan 소계 + ActFc 소계
                MonthlyAmounts planSubtotal = calcSubtotalFromItems(items, true);
                MonthlyAmounts actfcSubtotal = calcSubtotalFromItems(items, false);
                rowBuilder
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
                // PLAN / ACTFC: 단일 소계
                MonthlyAmounts subtotal = calcSubtotalFromItems(items, displayType == DisplayType.PLAN);
                rowBuilder
                        .totalAmount(subtotal.total())
                        .amountJan(subtotal.jan()).amountFeb(subtotal.feb())
                        .amountMar(subtotal.mar()).amountApr(subtotal.apr())
                        .amountMay(subtotal.may()).amountJun(subtotal.jun())
                        .amountJul(subtotal.jul()).amountAug(subtotal.aug())
                        .amountSep(subtotal.sep()).amountOct(subtotal.oct())
                        .amountNov(subtotal.nov()).amountDec(subtotal.dec());
            }

            rows.add(rowBuilder.build());
        }
        return rows;
    }

    /**
     * CostStructureMeasureData 한 건을 CostStructureItemResponse로 변환한다.
     */
    private CostStructureItemResponse buildItemResponse(int no, CostStructureMeasureData data,
            DisplayType displayType) {
        CostStructureItemResponse.CostStructureItemResponseBuilder builder =
                CostStructureItemResponse.builder()
                        .no(no)
                        .measureId(data.getMeasureId())
                        .currency(data.getCurrencyCode())
                        .unit(null); // TODO: 단위 정보 연동

        if (displayType == DisplayType.BOTH) {
            MonthlyAmounts plan = data.getPlanAmounts();
            MonthlyAmounts actfc = data.getActfcAmounts();
            builder
                    .totalAmountPlan(plan.total()).totalAmountActfc(actfc.total())
                    .amountJanPlan(plan.jan()).amountJanActfc(actfc.jan())
                    .amountFebPlan(plan.feb()).amountFebActfc(actfc.feb())
                    .amountMarPlan(plan.mar()).amountMarActfc(actfc.mar())
                    .amountAprPlan(plan.apr()).amountAprActfc(actfc.apr())
                    .amountMayPlan(plan.may()).amountMayActfc(actfc.may())
                    .amountJunPlan(plan.jun()).amountJunActfc(actfc.jun())
                    .amountJulPlan(plan.jul()).amountJulActfc(actfc.jul())
                    .amountAugPlan(plan.aug()).amountAugActfc(actfc.aug())
                    .amountSepPlan(plan.sep()).amountSepActfc(actfc.sep())
                    .amountOctPlan(plan.oct()).amountOctActfc(actfc.oct())
                    .amountNovPlan(plan.nov()).amountNovActfc(actfc.nov())
                    .amountDecPlan(plan.dec()).amountDecActfc(actfc.dec());
        } else {
            MonthlyAmounts amounts = displayType == DisplayType.PLAN
                    ? data.getPlanAmounts()
                    : data.getActfcAmounts();
            builder
                    .totalAmount(amounts.total())
                    .amountJan(amounts.jan()).amountFeb(amounts.feb())
                    .amountMar(amounts.mar()).amountApr(amounts.apr())
                    .amountMay(amounts.may()).amountJun(amounts.jun())
                    .amountJul(amounts.jul()).amountAug(amounts.aug())
                    .amountSep(amounts.sep()).amountOct(amounts.oct())
                    .amountNov(amounts.nov()).amountDec(amounts.dec());
        }

        return builder.build();
    }

    /**
     * 아이템 목록에서 월별 소계를 계산한다.
     * isPlan=true → Plan 필드 합산, isPlan=false → ActFc 필드 합산 (BOTH 모드)
     * PLAN/ACTFC 단일 모드에서는 isPlan=true/false 각각에 맞는 단일 필드 합산
     */
    private MonthlyAmounts calcSubtotalFromItems(List<CostStructureItemResponse> items, boolean isPlan) {
        if (isPlan) {
            // BOTH의 Plan 소계 또는 PLAN 단일 소계
            // PLAN 단일 모드: totalAmount/amountJan... 필드 사용
            // BOTH Plan 모드: totalAmountPlan/amountJanPlan... 필드 사용
            // items 빌드 시 PLAN이면 totalAmount, BOTH면 totalAmountPlan을 세팅하므로
            // 두 경우 모두 null-safe하게 합산
            BigDecimal total = sumItems(items, i -> coalesce(i.getTotalAmountPlan(), i.getTotalAmount()));
            BigDecimal jan = sumItems(items, i -> coalesce(i.getAmountJanPlan(), i.getAmountJan()));
            BigDecimal feb = sumItems(items, i -> coalesce(i.getAmountFebPlan(), i.getAmountFeb()));
            BigDecimal mar = sumItems(items, i -> coalesce(i.getAmountMarPlan(), i.getAmountMar()));
            BigDecimal apr = sumItems(items, i -> coalesce(i.getAmountAprPlan(), i.getAmountApr()));
            BigDecimal may = sumItems(items, i -> coalesce(i.getAmountMayPlan(), i.getAmountMay()));
            BigDecimal jun = sumItems(items, i -> coalesce(i.getAmountJunPlan(), i.getAmountJun()));
            BigDecimal jul = sumItems(items, i -> coalesce(i.getAmountJulPlan(), i.getAmountJul()));
            BigDecimal aug = sumItems(items, i -> coalesce(i.getAmountAugPlan(), i.getAmountAug()));
            BigDecimal sep = sumItems(items, i -> coalesce(i.getAmountSepPlan(), i.getAmountSep()));
            BigDecimal oct = sumItems(items, i -> coalesce(i.getAmountOctPlan(), i.getAmountOct()));
            BigDecimal nov = sumItems(items, i -> coalesce(i.getAmountNovPlan(), i.getAmountNov()));
            BigDecimal dec = sumItems(items, i -> coalesce(i.getAmountDecPlan(), i.getAmountDec()));
            return new MonthlyAmounts(total, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        } else {
            // BOTH의 ActFc 소계 또는 ACTFC 단일 소계
            BigDecimal total = sumItems(items, i -> coalesce(i.getTotalAmountActfc(), i.getTotalAmount()));
            BigDecimal jan = sumItems(items, i -> coalesce(i.getAmountJanActfc(), i.getAmountJan()));
            BigDecimal feb = sumItems(items, i -> coalesce(i.getAmountFebActfc(), i.getAmountFeb()));
            BigDecimal mar = sumItems(items, i -> coalesce(i.getAmountMarActfc(), i.getAmountMar()));
            BigDecimal apr = sumItems(items, i -> coalesce(i.getAmountAprActfc(), i.getAmountApr()));
            BigDecimal may = sumItems(items, i -> coalesce(i.getAmountMayActfc(), i.getAmountMay()));
            BigDecimal jun = sumItems(items, i -> coalesce(i.getAmountJunActfc(), i.getAmountJun()));
            BigDecimal jul = sumItems(items, i -> coalesce(i.getAmountJulActfc(), i.getAmountJul()));
            BigDecimal aug = sumItems(items, i -> coalesce(i.getAmountAugActfc(), i.getAmountAug()));
            BigDecimal sep = sumItems(items, i -> coalesce(i.getAmountSepActfc(), i.getAmountSep()));
            BigDecimal oct = sumItems(items, i -> coalesce(i.getAmountOctActfc(), i.getAmountOct()));
            BigDecimal nov = sumItems(items, i -> coalesce(i.getAmountNovActfc(), i.getAmountNov()));
            BigDecimal dec = sumItems(items, i -> coalesce(i.getAmountDecActfc(), i.getAmountDec()));
            return new MonthlyAmounts(total, jan, feb, mar, apr, may, jun, jul, aug, sep, oct, nov, dec);
        }
    }

    // ── 전체 합계 계산 ───────────────────────────────────────────────────

    private CostStructureTotalResponse calcTotal(List<CostStructureAccountRowResponse> rows, DisplayType displayType) {
        List<CostStructureItemResponse> items = rows.stream()
                .flatMap(row -> row.getItems().stream())
                .toList();

        if (displayType == DisplayType.BOTH) {
            return CostStructureTotalResponse.builder()
                    .totalAmountPlan(sum(items, CostStructureItemResponse::getTotalAmountPlan))
                    .totalAmountActfc(sum(items, CostStructureItemResponse::getTotalAmountActfc))
                    .amountJanPlan(sum(items, CostStructureItemResponse::getAmountJanPlan))
                    .amountJanActfc(sum(items, CostStructureItemResponse::getAmountJanActfc))
                    .amountFebPlan(sum(items, CostStructureItemResponse::getAmountFebPlan))
                    .amountFebActfc(sum(items, CostStructureItemResponse::getAmountFebActfc))
                    .amountMarPlan(sum(items, CostStructureItemResponse::getAmountMarPlan))
                    .amountMarActfc(sum(items, CostStructureItemResponse::getAmountMarActfc))
                    .amountAprPlan(sum(items, CostStructureItemResponse::getAmountAprPlan))
                    .amountAprActfc(sum(items, CostStructureItemResponse::getAmountAprActfc))
                    .amountMayPlan(sum(items, CostStructureItemResponse::getAmountMayPlan))
                    .amountMayActfc(sum(items, CostStructureItemResponse::getAmountMayActfc))
                    .amountJunPlan(sum(items, CostStructureItemResponse::getAmountJunPlan))
                    .amountJunActfc(sum(items, CostStructureItemResponse::getAmountJunActfc))
                    .amountJulPlan(sum(items, CostStructureItemResponse::getAmountJulPlan))
                    .amountJulActfc(sum(items, CostStructureItemResponse::getAmountJulActfc))
                    .amountAugPlan(sum(items, CostStructureItemResponse::getAmountAugPlan))
                    .amountAugActfc(sum(items, CostStructureItemResponse::getAmountAugActfc))
                    .amountSepPlan(sum(items, CostStructureItemResponse::getAmountSepPlan))
                    .amountSepActfc(sum(items, CostStructureItemResponse::getAmountSepActfc))
                    .amountOctPlan(sum(items, CostStructureItemResponse::getAmountOctPlan))
                    .amountOctActfc(sum(items, CostStructureItemResponse::getAmountOctActfc))
                    .amountNovPlan(sum(items, CostStructureItemResponse::getAmountNovPlan))
                    .amountNovActfc(sum(items, CostStructureItemResponse::getAmountNovActfc))
                    .amountDecPlan(sum(items, CostStructureItemResponse::getAmountDecPlan))
                    .amountDecActfc(sum(items, CostStructureItemResponse::getAmountDecActfc))
                    .build();
        }

        return CostStructureTotalResponse.builder()
                .totalAmount(sum(items, CostStructureItemResponse::getTotalAmount))
                .amountJan(sum(items, CostStructureItemResponse::getAmountJan))
                .amountFeb(sum(items, CostStructureItemResponse::getAmountFeb))
                .amountMar(sum(items, CostStructureItemResponse::getAmountMar))
                .amountApr(sum(items, CostStructureItemResponse::getAmountApr))
                .amountMay(sum(items, CostStructureItemResponse::getAmountMay))
                .amountJun(sum(items, CostStructureItemResponse::getAmountJun))
                .amountJul(sum(items, CostStructureItemResponse::getAmountJul))
                .amountAug(sum(items, CostStructureItemResponse::getAmountAug))
                .amountSep(sum(items, CostStructureItemResponse::getAmountSep))
                .amountOct(sum(items, CostStructureItemResponse::getAmountOct))
                .amountNov(sum(items, CostStructureItemResponse::getAmountNov))
                .amountDec(sum(items, CostStructureItemResponse::getAmountDec))
                .build();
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

    private BigDecimal sum(List<CostStructureItemResponse> items,
            Function<CostStructureItemResponse, BigDecimal> getter) {
        return items.stream()
                .map(getter)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumItems(List<CostStructureItemResponse> items,
            Function<CostStructureItemResponse, BigDecimal> getter) {
        return items.stream()
                .map(getter)
                .filter(v -> v != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal coalesce(BigDecimal first, BigDecimal second) {
        return first != null ? first : second;
    }
}
