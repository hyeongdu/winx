package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.nodemeasure.api.dto.PotentialPlanDetailItemRequest;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Potential Plan 연동용 스냅샷 (accountCode, accountName).
 * prev에는 detailList 없음. current에는 신규/수정 시 detailList 포함. trackingId는 미포함.
 */
@Getter
@Setter
@NoArgsConstructor
public class PotentialPlanChangeSnapshot {

    private Long potentialPlanId;
    private String accountCode;
    private String accountName;
    /** current 전용. prev 시 null */
    private List<PotentialPlanDetailItemRequest> detailList;
}
