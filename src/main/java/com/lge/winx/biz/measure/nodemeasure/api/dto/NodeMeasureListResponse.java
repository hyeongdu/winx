package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "NodeMeasure list response")
public class NodeMeasureListResponse {

    @Schema(description = "Measure ID", example = "1001")
    private Long id;

    @Schema(description = "Tracking ID", example = "TRK-2025-0001")
    private String trackingId;

    @Schema(description = "Measure name", example = "Cost Optimization")
    private String name;

    @Schema(description = "Approval info")
    private ApprovalInfo approvalInfo;

    @Schema(description = "Measure owner ID", example = "10001")
    private Long measureOwnerId;

    @Schema(description = "Submission info (current month)")
    private SubmissionResponse submission;

    @Schema(description = "Active tasks (today)")
    private List<TaskResponse> tasks;

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "Approval info")
    public static class ApprovalInfo {

        @Schema(description = "Measure level code", example = "IL1")
        private String measureLevelCode;

        @Schema(description = "Approval date-time", example = "2025-01-15T10:30:00")
        private LocalDate approvedDate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "Submission info")
    public static class SubmissionResponse {

        @Schema(description = "Submitted date-time", example = "2025-01-15T10:30:00")
        private LocalDateTime submittedDate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "Task info")
    public static class TaskResponse {

        @Schema(description = "Task action/status", example = "IN_PROGRESS")
        private String action;

        @Schema(description = "Start date", example = "2025-01-01")
        private LocalDate startDate;

        @Schema(description = "End date", example = "2025-01-31")
        private LocalDate endDate;
    }
}
