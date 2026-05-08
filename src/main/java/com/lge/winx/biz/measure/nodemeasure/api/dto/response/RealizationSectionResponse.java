package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Realization section response")
public class RealizationSectionResponse {

    // 화면 변경으로 사용하지 않음
    @Schema(description = "반영시작시점", example = "2026-02")
    private String realizationStartPoint;

    // 화면 변경으로 사용하지 않음
    @Schema(description = "누적개월수", example = "27")
    private Integer cumulativeMonths;

    // 화면 변경으로 사용하지 않음
    @Schema(description = "누적손익효과", example = "1.0")
    private String cumulativeProfitEffect;

    @Schema(description = "Currency", example = "KRW")
    private String currency;

    @Schema(description = "Realization Comment")
    private String realizationComment;

    @Schema(description = "Plan vs realization rows")
    private List<RealizationAggregateRowResponse> rows;


    @Schema(description = "Approval histories")
    private List<ApprovalHistoryDto> approvalHistories;
}
