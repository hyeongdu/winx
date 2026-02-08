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

    @Schema(description = "과제 상태 코드")
    private String taskStatusCode;

    @Schema(description = "시작일")
    private LocalDate startDate;

    @Schema(description = "종료일")
    private LocalDate endDate;

    @Schema(description = "코멘트")
    private String comment;

    @Schema(description = "정렬/추적용 ID")
    private Integer trackingId;
}
