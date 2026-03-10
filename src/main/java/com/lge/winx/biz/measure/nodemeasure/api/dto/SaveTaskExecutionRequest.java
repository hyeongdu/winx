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
@Schema(description = "실행 Task 저장 요청")
public class SaveTaskExecutionRequest {

    @NotNull
    @Schema(description = "Node Measure ID")
    private Long nodeMeasureId;

    @Valid
    @NotNull
    @Schema(description = "저장할 Task 목록")
    private List<SaveTaskExecutionItemRequest> tasks;
}
