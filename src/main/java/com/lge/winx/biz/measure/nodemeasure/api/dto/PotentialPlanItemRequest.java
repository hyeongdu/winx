package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Potential Plan 1건 + 상세 목록 (IL1 임시저장 요청)")
public class PotentialPlanItemRequest {

    @Schema(description = "Potential Plan ID (수정 시 기존 ID) - 최초등록시 null")
    private Long potentialPlanId;

    @Schema(description = "계정 코드")
    private String accountCode;

    @Schema(description = "계정명")
    private String accountName;

    @Schema(description = "정렬/추적용 ID")
    private Integer trackingId;

    @Schema(description = "연도별·월별 금액 상세 목록")
    private List<PotentialPlanDetailItemRequest> detailList;
}
