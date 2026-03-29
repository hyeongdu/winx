package com.lge.winx.biz.measure.report.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Report 미리보기 헤더 구조")
public class ReportPreviewColumn {

    @Schema(description = "row map의 key")
    private String key;

    @Schema(description = "실제 표시 라벨")
    private String label;

    @Schema(description = "1차 그룹명 (Potential View)")
    private String group1;

    @Schema(description = "2차 그룹명 (Scenario)")
    private String group2;

    @Schema(description = "3차 그룹명 (Year)")
    private String group3;
}
