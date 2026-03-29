package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "구체화 섹션 Task 정보")
public class ExecutionSectionTaskResponse {

    @Schema(description = "Task ID")
    private Long id;

    @Schema(description = "Measure ID")
    private Long measureId;

    @Schema(description = "Tracking ID")
    private String trackingId;

    @Schema(description = "status code")
    private String statusCode;

    @Schema(description = "status name")
    private String statusName;

    @Schema(description = "Action Plan")
    private String actionPlan;

    @Schema(description = "Issues & Remark")
    private String issuesRemark;

    @Schema(description = "PLAN 시작일")
    private LocalDate planStartDate;

    @Schema(description = "PLAN 종료일")
    private LocalDate planEndDate;

    @Schema(description = "Act/FC 시작일")
    private LocalDate actFcStartDate;

    @Schema(description = "Act/FC 종료일")
    private LocalDate actFcEndDate;

    @Schema(description = "vs Plan (일수 차이, 음수=일찍 완료)")
    private Integer diffEndDay;
}