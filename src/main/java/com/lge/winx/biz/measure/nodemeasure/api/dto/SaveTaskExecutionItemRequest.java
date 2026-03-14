package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "실행 Task 저장 항목 요청")
public class SaveTaskExecutionItemRequest {

    @Schema(description = "Task ID - null이면 신규 INSERT, 값이 있으면 UPDATE", nullable = true)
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

    @Schema(description = "정렬/추적용 ID")
    private Integer trackingId;
}
