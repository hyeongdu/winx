package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@Schema(description = "실행 Task 저장 항목 요청")
public class SaveTaskExecutionItemRequest {

    @NotNull
    @Schema(description = "Task ID", required = true)
    private Long id;

    @Schema(description = "Action Plan")
    private String action;

    @Schema(description = "Issues & Remark")
    private String remarks;

    @Schema(description = "상태 코드 (예: Completed, Started, ...)")
    private String taskStatusCode;

    @Schema(description = "Act/FC 시작일")
    private LocalDate actFcStartDate;

    @Schema(description = "Act/FC 종료일")
    private LocalDate actFcEndDate;
}
