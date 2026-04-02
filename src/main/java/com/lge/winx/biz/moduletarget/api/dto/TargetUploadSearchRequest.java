package com.lge.winx.biz.moduletarget.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Target Upload 검색 조건")
public record TargetUploadSearchRequest(
        @NotNull
        @Positive
        @Schema(description = "Business ID", example = "1")
        Long businessId,

        @Positive
        @Schema(description = "Module ID (미입력 시 전체)", example = "1")
        Long moduleId,

        @NotNull
        @Positive
        @Schema(description = "연도", example = "2026")
        Integer year
//        ,
//
//        @Schema(description = "시작 연도 (미입력 시 하한 없음)", example = "2026")
//        Integer startYear,
//
//        @Schema(description = "종료 연도 (미입력 시 상한 없음)", example = "2026")
//        Integer endYear
) {
//    @AssertTrue(message = "startYear must be less than or equal to endYear.")
//    public boolean isValidYearRange() {
//        return startYear == null || endYear == null || startYear <= endYear;
//    }
}
