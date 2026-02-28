package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "IL1 Measure 임시저장 (measure customized/account/assumption + task plan + potential plan)")
public class SaveNodeMeasureTemporaryIL1Request {

    @NotNull
    @Schema(description = "Measure ID")
    private Long measureId;

    @Schema(description = "Measure 맞춤 코드 (measure_customized_code)")
    private String measureCustomizedCode;

    @Schema(description = "Measure 빈도 코드 (measure_frequency_code)")
    private String measureFrequencyCode;

    @Schema(description = "Measure 계정 코드 (measure_account_code)")
    private String measureAccountCode;

    @Schema(description = "Measure 설명 (description)")
    private String description;

    @Schema(description = "Measure assumption (assumption_of_measure)")
    private String assumptionOfMeasure;

    @Schema(description = "Task Plan 목록")
    private List<@Valid TaskPlanItemRequest> taskPlanList;

    @Schema(description = "Potential Plan 목록")
    private List<@Valid PotentialPlanItemRequest> potentialPlanList;

    @Schema(description = "통화 코드 (미입력 시 KRW)", example = "KRW", allowableValues = {"KRW", "USD", "EUR"})
    private String currency;
}
