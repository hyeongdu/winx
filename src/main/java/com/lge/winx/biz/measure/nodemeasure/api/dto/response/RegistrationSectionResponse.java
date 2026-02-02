package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
/**
 * 패키지 내부 전용 DTO (외부에서 직접 사용하지 않음).
 */
@Schema(description = "등록 섹션 DTO")
class RegistrationSectionResponse {

    @Schema(description = "Module ID", example = "101")
    private Long moduleId;

    @Schema(description = "Module 이름", example = "Module A")
    private String moduleName;

    @Schema(description = "Workstream ID", example = "201")
    private Long workstreamId;

    @Schema(description = "Workstream 이름", example = "WS-A1")
    private String workstreamName;

    @Schema(description = "Project ID", example = "301")
    private Long projectId;

    @Schema(description = "Project 이름", example = "PRJ-A1-1")
    private String projectName;

    @Schema(description = "Initiative ID", example = "401")
    private Long initiativeId;

    @Schema(description = "Initiative 이름", example = "INI-A1-1-2")
    private String initiativeName;

    @Schema(description = "Measure 이름(과제명)", example = "Cost Optimization")
    private String measureName;

    @Schema(description = "Measure Type 코드", example = "MT01")
    private String measureTypeCode;

    @Schema(description = "Measure Type 이름", example = "Productivity")
    private String measureTypeName;

    @Schema(description = "Legal Entity 코드", example = "LGEKR")
    private String legalEntityCode;

    @Schema(description = "Legal Entity 이름", example = "LGEKR")
    private String legalEntityName;

    @Schema(description = "Cost Center 코드", example = "CC01")
    private String costCenterCode;

    @Schema(description = "Cost Center 이름", example = "경영관리담당")
    private String costCenterName;

    @Schema(description = "Status 코드", example = "STARTED")
    private String statusCode;

    @Schema(description = "Status 이름", example = "Started")
    private String statusName;

    @Schema(description = "Measure Owner ID", example = "10001")
    private Long measureOwnerId;

    @Schema(description = "Measure Owner 이름", example = "김광수 책임")
    private String measureOwnerName;

    @Schema(description = "Period 시작 (YYYY-MM)", example = "2025-01")
    private String periodStart;

    @Schema(description = "Period 종료 (YYYY-MM)", example = "2025-12")
    private String periodEnd;

    @Schema(description = "승인 내역 목록")
    private List<ApprovalHistoryDto> approvalHistories;
}
