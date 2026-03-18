package com.lge.winx.biz.measure.coststructure.domain;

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
}
