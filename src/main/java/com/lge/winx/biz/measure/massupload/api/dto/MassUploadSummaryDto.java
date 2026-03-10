package com.lge.winx.biz.measure.massupload.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 스펙 6.1 응답의 summary. totalRows = appliedCount + notAppliedCount */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Mass Upload 요약 (totalRows = appliedCount + notAppliedCount)")
public class MassUploadSummaryDto {

    @Schema(description = "검증 대상 전체 행 수 (3개 시트 합)")
    private int totalRows;

    @Schema(description = "적용된 행 수")
    private int appliedCount;

    @Schema(description = "미적용(검증 실패) 행 수")
    private int notAppliedCount;
}
