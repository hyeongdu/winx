package com.lge.winx.biz.measure.submission.api.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "나의 Measure List (제출 현황) 조회 요청")
public class MySubmissionMeasureListRequest {

    @NotNull(message = "businessId는 필수값입니다.")
    @Schema(description = "Business ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;

    @Schema(description = "검색어 (MeasureId 또는 Measure명 포함)", example = "M-0001")
    private String search;

    @Schema(description = "Page number (0-based)", example = "0")
    private Integer page = 0;

    @Schema(description = "Page size", example = "20")
    private Integer size = 20;
}
