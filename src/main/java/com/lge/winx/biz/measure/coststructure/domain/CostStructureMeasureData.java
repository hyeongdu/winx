package com.lge.winx.biz.measure.coststructure.domain;

import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CostStructureMeasureData {

    private final String measureId;      // NodeMeasure.trackingId
    private final String measureName;    // NodeMeasure.name
    private final String accountCode;
    private final String accountName;
    private final String currencyCode;   // NodeMeasure.currencyCode
    private final MonthlyAmounts planAmounts;   // PLAN, BOTH일 때 세팅. 없으면 MonthlyAmounts.ZERO
    private final MonthlyAmounts actfcAmounts;  // ACTFC, BOTH일 때 세팅. 없으면 MonthlyAmounts.ZERO

    /**
     * 환율 맵을 받아 planAmounts, actfcAmounts에 환율을 적용한 새 CostStructureMeasureData 반환.
     * currencyCode가 맵에 없으면 (KRW 등) 원본 금액 그대로 반환.
     */
    public CostStructureMeasureData applyExchangeRate(Map<String, ExchangeRateByMonth> rateMap) {
        ExchangeRateByMonth rate = currencyCode != null
                ? rateMap.get(currencyCode.toUpperCase())
                : null;
        return CostStructureMeasureData.builder()
                .measureId(measureId)
                .measureName(measureName)
                .accountCode(accountCode)
                .accountName(accountName)
                .currencyCode(currencyCode)
                .planAmounts(planAmounts.applyRate(rate).withRecalculatedTotal())
                .actfcAmounts(actfcAmounts.applyRate(rate).withRecalculatedTotal())
                .build();
    }
}
