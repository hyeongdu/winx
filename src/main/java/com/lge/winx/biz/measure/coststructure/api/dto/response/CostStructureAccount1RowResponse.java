package com.lge.winx.biz.measure.coststructure.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Cost Structure account1(대분류) 그룹 행 (소계 포함, account2 하위 그룹 포함)")
public class CostStructureAccount1RowResponse {

    @Schema(description = "account1 코드 (대분류)", example = "AC01")
    private String account1Code;

    @Schema(description = "account1 명칭 (대분류)", example = "인건비")
    private String account1Name;

    @Schema(description = "account2 코드 (대분류)", example = "AC01")
    private String account2Code;

    @Schema(description = "account2 명칭 (대분류)", example = "인건비")
    private String account2Name;

    @Schema(description = "PLAN 월별 금액 (PLAN 또는 BOTH 요청 시 포함)")
    private CostStructureAmountsResponse plan;

    @Schema(description = "ACTFC 월별 금액 (ACTFC 또는 BOTH 요청 시 포함)")
    private CostStructureAmountsResponse actfc;
}
