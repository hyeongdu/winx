package com.lge.winx.biz.measure.report.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Report 미리보기 요청")
public class ReportPreviewRequest {

    @NotNull
    @Schema(description = "사업 노드 ID")
    private Long nodeBusinessId;

    @Schema(description = "행(Row) 필드 목록")
    private List<String> rowFields;

    @Schema(description = "열(Column) 필드 목록")
    private List<String> columnFields;

    @Schema(description = "필터 설정")
    private ReportFilters filters;

}
