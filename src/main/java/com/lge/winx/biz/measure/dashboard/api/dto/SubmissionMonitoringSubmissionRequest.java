package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Submission Monitoring 목록 조회 요청")
public class SubmissionMonitoringSubmissionRequest {

    @NotNull
    @Schema(description = "사업 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long businessId;

    @Schema(
            description = "제출 상태 필터 (코드: SUBMITTED=제출 완료, PENDING=제출 대기, NOT_SUBMITTED=미제출)")
    private SubmissionStatus submissionStatus;

    @Schema(description = "모듈 ID")
    private Long moduleId;

    @Schema(description = "워크스트림 ID")
    private Long workstreamId;

    @Schema(description = "프로젝트 ID")
    private Long projectId;

    @Schema(description = "이니셔티브 ID")
    private Long initiativeId;

    @Schema(description = "node_measure.id")
    private Long measureId;

    @Schema(description = "키워드(부서/Owner/Measure명). null 또는 trim 후 blank면 미적용")
    private String keyword;
}
