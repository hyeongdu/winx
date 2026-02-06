package com.lge.winx.biz.measure.approval.api.dto;

import com.lge.winx.common.enums.MeasureLevelCode;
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
@Schema(description = "레벨상향 승인 요청. measure_id, comment, 상향 목표 레벨(IL1~IL4) 전달.")
public class CreateLevelUpApprovalRequest {

    @NotNull
    @Schema(description = "Measure ID (node_measure.id)", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeMeasureId;

    @Schema(description = "승인 요청 코멘트")
    private String comment;

    @NotNull
    @Schema(description = "상향 목표 레벨 (IL1=00→01, IL2=01→02, IL3=02→03, IL4=03→04)", requiredMode = Schema.RequiredMode.REQUIRED)
    private MeasureLevelCode toLevelCode;
}
