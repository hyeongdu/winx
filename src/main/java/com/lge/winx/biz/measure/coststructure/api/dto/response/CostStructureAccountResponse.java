package com.lge.winx.biz.measure.coststructure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Cost Structure 계정별 Measure 목록 응답")
public class CostStructureAccountResponse {

    @Schema(description = "전체 건수 (페이지네이션용)", example = "100")
    private Long totalCount;

    @Schema(description = "Measure 목록")
    private List<CostStructureAccountItemResponse> items;
}
