package com.lge.winx.biz.measure.coststructure.application;

import com.lge.winx.biz.biznodes.persistence.port.InitiativeContextQueryPort;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureAccountRequest;
import com.lge.winx.biz.measure.coststructure.api.dto.request.CostStructureSearchRequest.DisplayType;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountItemResponse;
import com.lge.winx.biz.measure.coststructure.api.dto.response.CostStructureAccountResponse;
import com.lge.winx.biz.measure.coststructure.application.port.CostStructureAccountQueryUseCase;
import com.lge.winx.biz.measure.coststructure.domain.CostStructureMeasureData;
import com.lge.winx.biz.measure.coststructure.domain.ExchangeRateByMonth;
import com.lge.winx.biz.measure.coststructure.domain.MonthlyAmounts;
import com.lge.winx.biz.measure.coststructure.persistence.repository.CostStructureQuerydslRepository;
import com.lge.winx.fx.api.dto.ExchangeRateByYearResponse;
import com.lge.winx.fx.api.dto.ExchangeRateQueryRequest;
import com.lge.winx.fx.api.dto.ExchangeRateQueryResponse;
import com.lge.winx.fx.application.port.ExchangeRateQueryUseCase;
import com.lge.winx.fx.domain.enums.CurrencyCode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CostStructureAccountQueryService implements CostStructureAccountQueryUseCase {

    private final CostStructureQuerydslRepository costStructureQuerydslRepository;
    private final InitiativeContextQueryPort initiativeContextQueryPort;
    private final ExchangeRateQueryUseCase exchangeRateQueryService;

    @Override
    public CostStructureAccountResponse getCostStructureByAccount(CostStructureAccountRequest request) {
        List<Long> initiativeIds = initiativeContextQueryPort.findInitiativeIdsByNode(
                request.getBusinessId(),
                request.getModuleId(),
                request.getWorkstreamId(),
                request.getProjectId(),
                request.getInitiativeId());

        if (initiativeIds != null && initiativeIds.isEmpty()) {
            return CostStructureAccountResponse.builder().totalCount(0L).items(List.of()).build();
        }

        // 1. 전체 건수 조회
        long totalCount = costStructureQuerydslRepository.countAccountItems(request, initiativeIds);
        if (totalCount == 0) {
            return CostStructureAccountResponse.builder().totalCount(0L).items(List.of()).build();
        }

        // 2. 페이지 데이터 조회 (환율 미적용 raw 데이터)
        List<CostStructureMeasureData> measureDataList =
                costStructureQuerydslRepository.findAccountItems(request, initiativeIds);

        // 3. 고유 foreignCurrencies 추출 (KRW 제외)
        Set<String> foreignCurrencies = measureDataList.stream()
                .map(CostStructureMeasureData::getCurrencyCode)
                .filter(c -> c != null && !CurrencyCode.KRW.getCode().equalsIgnoreCase(c))
                .collect(Collectors.toSet());

        // 4. currency별 환율 조회 → Map<currencyCode, ExchangeRateByMonth> 구성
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

            ExchangeRateByYearResponse byYear = (rateResponse != null
                    && rateResponse.getByYear() != null
                    && !rateResponse.getByYear().isEmpty())
                    ? rateResponse.getByYear().getFirst()
                    : null;

            exchangeRateMap.put(currencyCodeStr.toUpperCase(), ExchangeRateByMonth.from(byYear));
        }

        // 5. 환율 적용 후 DisplayType에 따라 CostStructureAccountItemResponse로 조립
        DisplayType effectiveDisplayType = request.getDisplayType() != null
                ? request.getDisplayType()
                : DisplayType.PLAN;

        List<CostStructureAccountItemResponse> items = measureDataList.stream()
                .map(data -> buildItemResponse(data.applyExchangeRate(exchangeRateMap), effectiveDisplayType))
                .toList();

        return CostStructureAccountResponse.builder()
                .totalCount(totalCount)
                .items(items)
                .build();
    }

    /**
     * CostStructureMeasureData와 환율 적용된 금액을 DisplayType에 따라 응답 DTO로 조립한다.
     */
    private CostStructureAccountItemResponse buildItemResponse(
            CostStructureMeasureData data, DisplayType displayType) {

        CostStructureAccountItemResponse.CostStructureAccountItemResponseBuilder builder =
                CostStructureAccountItemResponse.builder()
                        .measureId(data.getMeasureId())
                        .measureName(data.getMeasureName());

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
                    ? data.getPlanAmounts() : data.getActfcAmounts();
            builder
                    .totalAmount(amounts.total())
                    .amountJan(amounts.jan()).amountFeb(amounts.feb()).amountMar(amounts.mar())
                    .amountApr(amounts.apr()).amountMay(amounts.may()).amountJun(amounts.jun())
                    .amountJul(amounts.jul()).amountAug(amounts.aug()).amountSep(amounts.sep())
                    .amountOct(amounts.oct()).amountNov(amounts.nov()).amountDec(amounts.dec());
        }

        return builder.build();
    }
}
