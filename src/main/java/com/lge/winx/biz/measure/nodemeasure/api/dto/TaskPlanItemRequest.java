package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Task Plan 1건 (IL1 임시저장 요청)")
public class TaskPlanItemRequest {

    @Schema(description = "Task Plan ID (수정 시 기존 ID) - 최초 등록 시 null")
    private Long taskPlanId;

    @Schema(description = "과제명")
    private String name;

    @Schema(description = "시작일")
    private LocalDate startDate;

    @Schema(description = "종료일")
    private LocalDate endDate;

    @Schema(description = "정렬/추적용 ID")
    private Integer trackingId;

    /** Task 상태 코드(com_code.task_status_code). Plan 단계에서는 null 허용 */
    @Schema(description = "Task 상태 코드(Plan 단계에서는 선택, null 가능)")
    private String taskStatusCode;
}
