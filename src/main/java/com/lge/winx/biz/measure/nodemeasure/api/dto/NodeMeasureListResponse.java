package com.lge.winx.biz.measure.nodemeasure.api.dto;

import com.lge.winx.common.api.dto.ComCodeResponse;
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

    @Schema(description = "Measure Name", example = "Cost Optimization")
    private String name;

    @Schema(description = "Status", example = "Started")
    private String status;

    @Schema(description = "Department")
    private ComCodeResponse department;

    @Schema(description = "IL (승인일시)")
    private ApprovalInfo approvalInfo;

    @Schema(description = "Owner", example = "10001")
    private String measureOwner;

    @Schema(description = "Monthly Submission")
    private SubmissionResponse submission;

    @Schema(description = "Annual Potential(백만원)")
    private Long annualPotential;

    @Schema(description = "Current Task (started기준)")
    private List<TaskResponse> tasks;


    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "승인일시")
    public static class ApprovalInfo {

        @Schema(description = "IL", example = "IL1")
        private String levelCode;

        @Schema(description = "승인일시", example = "2025-01-15")
        private LocalDate date;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "Submission info")
    public static class SubmissionResponse {

        @Schema(description = "제출 상태", example = "제출대기")
        private String submissionStatus;

        @Schema(description = "승인일시", example = "2025-01-15")
        private LocalDate date;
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
