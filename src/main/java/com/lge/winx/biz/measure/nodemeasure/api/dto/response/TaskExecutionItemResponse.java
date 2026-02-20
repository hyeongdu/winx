package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.common.api.dto.ComCodeResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Task 항목 응답")
public class TaskExecutionItemResponse {

    @Schema(description = "Task ID")
    private Long id;

    @Schema(description = "No (Tracking ID)")
    private Integer trackingId;

    @Schema(description = "Action Plan")
    private String action;

    @Schema(description = "Issues & Remark")
    private String remarks;

    @Schema(description = "상태 (코드 + 이름)")
    private ComCodeResponse taskStatus;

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
