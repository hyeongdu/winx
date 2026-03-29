package com.lge.winx.biz.measure.report.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "Report 즐겨찾기 정보 응답")
public class ReportPivotResponse {

    private Long id;
    private Long nodeBusinessId;
    private String name;
    private String reqId;

    private Boolean isMeasureId;
    private Boolean isModule;
    private Boolean isWorkstream;
    private Boolean isProject;
    private Boolean isInitiative;
    private Boolean isMeasureName;
    private Boolean isImplementationLevel;
    private Boolean isStatus;
    private Boolean isLegalEntity;
    private Boolean isDepartment;
    private Boolean isMeasureOwner;
    private Boolean isStartYear;
    private Boolean isEndYear;
    private Boolean isMeasureType;
    private Boolean isFrequency;
    private Boolean isCustomized;
    private Boolean isMeasureDescription;
    private Boolean isAssumptionOfMeasure;
    private Boolean isModuleLeader;
    private Boolean isController;
    private Boolean isOhAccount;
    private Boolean isCreationDate;
    private Boolean isApprovedDate;
    private Boolean isMonthlySubmission;
    private Boolean isSubmissionDate;
    private Boolean isActionPlan;
    private Boolean isIssuesAndRemarks;
    private Boolean isTaskStatus;
    private Boolean isStartDatePlan;
    private Boolean isEndDatePlan;
    private Boolean isStartDateActFc;
    private Boolean isEndDateActFc;
    private Boolean isPotentialView;
    private Boolean isAccountLarge;
    private Boolean isAccountMedium;
    private Boolean isInputCurrency;
    private Boolean isPotentialScenario;
    private Boolean isPotentialYear;

    @Schema(description = "등록일시")
    private LocalDateTime regDtm;

}
