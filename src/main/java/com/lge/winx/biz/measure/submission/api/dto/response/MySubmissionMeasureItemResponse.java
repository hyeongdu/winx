package com.lge.winx.biz.measure.submission.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "나의 Measure List (제출 현황) 아이템 응답 DTO")
public class MySubmissionMeasureItemResponse {

    @Schema(description = "Node Measure ID", example = "10")
    private Long measureId;

    @Schema(description = "Measure 식별 코드", example = "M-0001")
    private String trackingId;

    @Schema(description = "Measure 이름", example = "Cost Reduction Initiative")
    private String measureName;

    @Schema(description = "진행 상태명 (ComMeasureStatusCode 활용)", example = "Started")
    private String measureStatus;

    @Schema(description = "제출 상태 (true: 제출완료, false: 대기중)", example = "true")
    private Boolean isSubmitted;
}
