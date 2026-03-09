package com.lge.winx.biz.measure.nodemeasure.application.dto;

import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * POTENTIAL - UPDATE[ACT/FC] 연동용 한 번에 처리 명령.
 * measureId·통화(from/to)·수정·추가 건 Map을 함께 넘겨 연동에서 한 번에 처리.
 */
@Getter
@Setter
@NoArgsConstructor
public class PotentialPlanUpdateCommand {

    private Long measureId;
    private String fromCurrencyCode;
    private String toCurrencyCode;
    /** potentialPlanId → (prev, current). 수정 건: accountCode/accountName 변경 시만. 신규 건: prev=null, current에 detailList 포함 */
    private Map<Long, PotentialPlanChangeDto> changes;
}
