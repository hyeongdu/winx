package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Realization 집계 row (PLAN / REALIZATION / GAP / ACHIEVEMENT_RATE)")
public class RealizationAggregateRowResponse {

    @Schema(description = "Row type", example = "PLAN")
    private String type;

    @Schema(description = "연도별 월간 집계 상세 목록 (연도 수만큼 추가됨)")
    private List<RealizationYearDetailResponse> details;
}
