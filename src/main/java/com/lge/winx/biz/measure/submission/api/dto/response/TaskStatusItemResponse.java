package com.lge.winx.biz.measure.submission.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Getter;
import java.time.LocalDate;

@Getter
@Builder
@Schema(description = "Task 현황 아이템 응답 DTO")
public class TaskStatusItemResponse {

    @Schema(description = "NO (순번 등)", example = "1")
    private Integer no;

    @Schema(description = "Action Plan (Task 명)", example = "용역업체와 사전 합의")
    private String actionPlan;

    @Schema(description = "Issues & Remark (코멘트)", example = "인원축소안 수용 검토 협의")
    private String issuesAndRemark;

    @Schema(description = "진행 상태", example = "Completed")
    private String status;

    @Schema(description = "PLAN Start (계획 시작일)", example = "2025-11-24")
    private LocalDate planStart;

    @Schema(description = "PLAN End (계획 종료일)", example = "2025-12-30")
    private LocalDate planEnd;

    @Schema(description = "Act/FC Start (실행/예상 시작일)", example = "2025-11-24")
    private LocalDate actFcStart;

    @Schema(description = "Act/FC End (실행/예상 종료일)", example = "2025-12-30")
    private LocalDate actFcEnd;

    @Schema(description = "vs Plan (일정 차이)", example = "0")
    private Integer vsPlan;
}
