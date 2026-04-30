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

    @Schema(description = "정렬 조건 (허용 필드: isSubmitted, trackingId, measureName). 기본값: regDtm,desc (제출일시 최근순)",
            example = "regDtm,desc")
    private String sort = "regDtm,desc";

    @Schema(description = "이동할 Measure ID. 지정 시 해당 measure가 포함된 페이지를 기본 정렬(regDtm,desc) 기준으로 응답", example = "10")
    private Long measureId;

    @Schema(description = "이동할 Tracking ID. measureId와 함께 지정 시 measureId 우선", example = "M-0001")
    private String targetTrackingId;

    @Schema(description = "조회 연도", example = "2025")
    private Integer year;

}
