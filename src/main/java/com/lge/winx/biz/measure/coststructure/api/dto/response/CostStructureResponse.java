package com.lge.winx.biz.measure.coststructure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Cost Structure 조회 응답 (합계 행 포함 flat 목록)")
public class CostStructureResponse {

    @Schema(description = "합계 행(Operating Income) + account1/account2 소계 행 flat 목록 (account2 행 안에 Measure items 포함)")
    private List<CostStructureAccount1RowResponse> rows;
}
