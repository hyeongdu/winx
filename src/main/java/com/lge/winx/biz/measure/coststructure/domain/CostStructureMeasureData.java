package com.lge.winx.biz.measure.coststructure.domain;

import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class CostStructureMeasureData {

    private final String measureId;      // NodeMeasure.trackingId
    private final String measureName;    // NodeMeasure.name
    private final String account2Code;   // MeasureAccount level=2 코드
    private final String account2Name;   // MeasureAccount level=2 이름
    private final Integer account2SortOrder; // MeasureAccount level=2 정렬 순서
    private final String account1Code;   // MeasureAccount level=1 코드 (부모)
    private final String account1Name;   // MeasureAccount level=1 이름 (부모)
    private final Integer account1SortOrder; // MeasureAccount level=1 정렬 순서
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
                .measureId(this.measureId)
                .measureName(this.measureName)
                .account2Code(this.account2Code)
                .account2Name(this.account2Name)
                .account2SortOrder(this.account2SortOrder)
                .account1Code(this.account1Code)
                .account1Name(this.account1Name)
                .account1SortOrder(this.account1SortOrder)
                .currencyCode(this.currencyCode)
                .planAmounts(this.planAmounts.applyRate(rate).withRecalculatedTotal())
                .actfcAmounts(this.actfcAmounts.applyRate(rate).withRecalculatedTotal())
                .build();
    }

    /**
     * MeasureAccount 테이블 조회 결과로 account 정보를 enrichment한 새 인스턴스를 반환한다.
     * account2Name은 DB에서 가져온 정확한 값으로 교체되며, account1(부모) 정보도 함께 설정된다.
     */
    public CostStructureMeasureData withAccountInfo(
            String account2Name, Integer account2SortOrder,
            String account1Code, String account1Name, Integer account1SortOrder) {
        return CostStructureMeasureData.builder()
                .measureId(this.measureId)
                .measureName(this.measureName)
                .account2Code(this.account2Code)
                .account2Name(account2Name)
                .account2SortOrder(account2SortOrder)
                .account1Code(account1Code)
                .account1Name(account1Name)
                .account1SortOrder(account1SortOrder)
                .currencyCode(this.currencyCode)
                .planAmounts(this.planAmounts)
                .actfcAmounts(this.actfcAmounts)
                .build();
    }
}
