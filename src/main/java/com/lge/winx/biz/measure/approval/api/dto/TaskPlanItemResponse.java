package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 01→02 PLAN→IMPLEMENTATION(IL2) 승인 요청 시 Task Plan 1건 (measure_task_plan) — 프론트 노출용
 */
@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "Task Plan 1건")
public class TaskPlanItemResponse {

    @Schema(description = "Task Plan ID (재승인 요청 시 기존 ID, 없으면 null)")
    private Long taskPlanId;

    @Schema(description = "과제명", example = "과제명")
    private String name;

    @Schema(description = "과제 상태 코드(Plan 단계에서는 null 가능)", example = "TS01")
    private String taskStatusCode;

    @Schema(description = "시작일")
    private LocalDate startDate;

    @Schema(description = "종료일")
    private LocalDate endDate;

    @Schema(description = "코멘트")
    private String comment;

    @Schema(description = "정렬/추적용 ID (measure_task_plan.tracking_id)")
    private Integer trackingId;
}
