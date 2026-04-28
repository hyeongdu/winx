package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Potential 항목 응답")
public class PotentialExecutionItemResponse {

    @Schema(description = "Measure Potential ID")
    private Long id;

    @Schema(description = "부모 계정 코드")
    private String parentAccountCode;

    @Schema(description = "부모 계정명")
    private String parentAccountCodeName;

    @Schema(description = "계정 코드")
    private String measureAccountCode;

    @Schema(description = "계정명")
    private String measureAccountCodeName;

    @Schema(description = "계정 명")
    private String measureAccountName;

    @Schema(description = "정렬/추적용 ID")
    private Integer trackingId;

    @Schema(description = "연도별 금액 상세 목록")
    private List<PotentialExecutionDetailItemResponse> details;
}
