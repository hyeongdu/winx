package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Getter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "레벨상향 승인 요청. measure_id, comment, 요청 시점 레벨(fromMeasureLevelCode) 전달. 내부에서 목표 레벨(to) 유도.")
public class CreateLevelUpApprovalRequest {

    @NotNull
    @Schema(description = "Measure ID (node_measure.id)", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeMeasureId;

    @Schema(description = "승인 요청 코멘트")
    private String comment;

    @NotNull
    @Schema(description = "요청 시점 레벨 코드 (from -> to 에서 from 레벨)", example = "01", requiredMode = Schema.RequiredMode.REQUIRED)
    private String measureLevelCode;
}
