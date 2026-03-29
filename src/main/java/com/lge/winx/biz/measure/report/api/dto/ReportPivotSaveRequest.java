package com.lge.winx.biz.measure.report.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Report 즐겨찾기 저장 요청")
public class ReportPivotSaveRequest {
    @Schema(description = "즐겨찾기 ID (수정 시 필수)", example = "1")
    private Long id;

    @NotNull
    @Schema(description = "사업 노드 ID", example = "1")
    private Long nodeBusinessId;

    @NotBlank
    @Schema(description = "즐겨찾기 이름", example = "나의 리포트 설정")
    private String name;

    @NotBlank
    @Schema(description = "요청 ID", example = "REQ_001")
    private String reqId;

    private Boolean isMeasureId = false;
    private Boolean isModule = false;
    private Boolean isWorkstream = false;
    private Boolean isProject = false;
    private Boolean isInitiative = false;
    private Boolean isMeasureName = false;
    private Boolean isImplementationLevel = false;
    private Boolean isStatus = false;
    private Boolean isLegalEntity = false;
    private Boolean isDepartment = false;
    private Boolean isMeasureOwner = false;
    private Boolean isStartYear = false;
    private Boolean isEndYear = false;
    private Boolean isMeasureType = false;
    private Boolean isFrequency = false;
    private Boolean isCustomized = false;
    private Boolean isMeasureDescription = false;
    private Boolean isAssumptionOfMeasure = false;
    private Boolean isModuleLeader = false;
    private Boolean isController = false;
    private Boolean isOhAccount = false;
    private Boolean isCreationDate = false;
    private Boolean isApprovedDate = false;
    private Boolean isMonthlySubmission = false;
    private Boolean isSubmissionDate = false;
    private Boolean isActionPlan = false;
    private Boolean isIssuesAndRemarks = false;
    private Boolean isTaskStatus = false;
    private Boolean isStartDatePlan = false;
    private Boolean isEndDatePlan = false;
    private Boolean isStartDateActFc = false;
    private Boolean isEndDateActFc = false;
    private Boolean isPotentialView = false;
    private Boolean isAccountLarge = false;
    private Boolean isAccountMedium = false;
    private Boolean isInputCurrency = false;
    private Boolean isPotentialScenario = false;
    private Boolean isPotentialYear = false;


}
