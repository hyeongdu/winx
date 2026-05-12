package com.lge.winx.biz.measure.nodemeasure.api.dto;

import com.lge.winx.common.api.dto.ComCodeResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@NoArgsConstructor
@Schema(description = "NodeMeasure list response")
public class NodeMeasureListResponse {

    @Schema(description = "Measure ID", example = "1001")
    private Long id;

    @Schema(description = "Tracking ID", example = "TRK-2025-0001")
    private String trackingId;

    @Schema(description = "Measure name", example = "Cost Optimization")
    private String name;

    @Schema(description = "Status", example = "Started")
    private String status;

    @Schema(description = "Department")
    private ComCodeResponse department;

    @Schema(description = "Approval info")
    private ApprovalInfo approvalInfo;

    @Schema(description = "Owner name", example = "Tester")
    private String measureOwner;

    @Schema(description = "Owner position name", example = "Manager")
    private String measureOwnerPosition;

    @Schema(description = "Monthly submission")
    private SubmissionResponse submission;

    @Schema(description = "Annual potential")
    private Long annualPotential;

    @Schema(description = "Current task")
    private TaskResponse tasks;

    @Schema(description = "최근 수정일", example = "2026-02-20T10:30:00")
    private LocalDateTime updDtm;

    @Schema(description = "Measure 보안 여부 (node_measure.is_secure)")
    private Boolean isSecure;

    @Schema(description = "Submission 제출 가능 여부 (PMO/ADMIN이면 true, 그 외 measureOwner 본인이면 true)", example = "true")
    private Boolean canSubmit;

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "Approval info")
    public static class ApprovalInfo {

        @Schema(description = "Level code", example = "IL1")
        private String levelCode;

        @Schema(description = "Approval date", example = "2025-01-15")
        private LocalDate date;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @Schema(description = "Submission info")
    public static class SubmissionResponse {

        @Schema(description = "Submission status", example = "SUBMITTED")
        private String submissionStatus;

        @Schema(description = "Submission date", example = "2025-01-15")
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

        @Schema(description = "days", example = "2")
        private int days;
    }
}
