package com.lge.winx.biz.measure.report.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Report 미리보기 응답")
public class ReportPreviewResponse {

    @Schema(description = "데이터 헤더 목록 (표시용 이름)")
    private List<String> headers;

    @Schema(description = "데이터 헤더 구조 정보 (View/Scenario/Year 포함)")
    private List<ReportPreviewColumn> columns;

    @Schema(description = "데이터 행 목록 (Key-Value 형식)")
    private List<Map<String, Object>> rows;

}
