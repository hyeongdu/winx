package com.lge.winx.biz.measure.coststructure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Cost Structure 조회 응답")
public class CostStructureResponse {

    @Schema(description = "통화 코드", example = "KRW")
    private String currency;

    @Schema(description = "전체 NodeMeasure 건수 (페이징 기준)", example = "4")
    private long totalElements;

    @Schema(description = "전체 합계 (기타KPI 제외) - 하드코딩 예정")
    private CostStructureTotalResponse total;

    @Schema(description = "계정별 그룹 목록 (소계 + 하위 Measure items 포함)")
    private List<CostStructureAccountRowResponse> rows;
}
