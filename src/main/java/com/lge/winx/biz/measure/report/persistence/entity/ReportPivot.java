package com.lge.winx.biz.measure.report.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicInsert;

@Entity
@Table(name = "report_pivot")
@Getter
@Setter
@NoArgsConstructor
@DynamicInsert
public class ReportPivot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "node_business_id", nullable = false)
    private Long nodeBusinessId;

    @Column(name = "name", length = 200, nullable = false)
    private String name;

    @Column(name = "req_id", length = 255, nullable = false)
    private String reqId;

    @Column(name = "is_measure_id")
    private Boolean isMeasureId;

    @Column(name = "is_module")
    private Boolean isModule;

    @Column(name = "is_workstream")
    private Boolean isWorkstream;

    @Column(name = "is_project")
    private Boolean isProject;

    @Column(name = "is_initiative")
    private Boolean isInitiative;

    @Column(name = "is_measure_name")
    private Boolean isMeasureName;

    @Column(name = "is_implementation_level")
    private Boolean isImplementationLevel;

    @Column(name = "is_status")
    private Boolean isStatus;

    @Column(name = "is_legal_entity")
    private Boolean isLegalEntity;

    @Column(name = "is_department")
    private Boolean isDepartment;

    @Column(name = "is_measure_owner")
    private Boolean isMeasureOwner;

    @Column(name = "is_start_year")
    private Boolean isStartYear;

    @Column(name = "is_end_year")
    private Boolean isEndYear;

    @Column(name = "is_measure_type")
    private Boolean isMeasureType;

    @Column(name = "is_frequency")
    private Boolean isFrequency;

    @Column(name = "is_customized")
    private Boolean isCustomized;

    @Column(name = "is_measure_description")
    private Boolean isMeasureDescription;

    @Column(name = "is_assumption_of_measure")
    private Boolean isAssumptionOfMeasure;

    @Column(name = "is_module_leader")
    private Boolean isModuleLeader;

    @Column(name = "is_controller")
    private Boolean isController;

    @Column(name = "is_oh_account")
    private Boolean isOhAccount;

    @Column(name = "is_creation_date")
    private Boolean isCreationDate;

    @Column(name = "is_approved_date")
    private Boolean isApprovedDate;

    @Column(name = "is_monthly_submission")
    private Boolean isMonthlySubmission;

    @Column(name = "is_submission_date")
    private Boolean isSubmissionDate;

    @Column(name = "is_action_plan")
    private Boolean isActionPlan;

    @Column(name = "is_issues_and_remarks")
    private Boolean isIssuesAndRemarks;

    @Column(name = "is_task_status")
    private Boolean isTaskStatus;

    @Column(name = "is_start_date_plan")
    private Boolean isStartDatePlan;

    @Column(name = "is_end_date_plan")
    private Boolean isEndDatePlan;

    @Column(name = "is_start_date_act_fc")
    private Boolean isStartDateActFc;

    @Column(name = "is_end_date_act_fc")
    private Boolean isEndDateActFc;

    @Column(name = "is_potential_view")
    private Boolean isPotentialView;

    @Column(name = "is_account_large")
    private Boolean isAccountLarge;

    @Column(name = "is_account_medium")
    private Boolean isAccountMedium;

    @Column(name = "is_input_currency")
    private Boolean isInputCurrency;

    @Column(name = "is_potential_scenario")
    private Boolean isPotentialScenario;

    @Column(name = "is_potential_year")
    private Boolean isPotentialYear;

    @Column(name = "reg_id", length = 255, nullable = false)
    private String regId;

    @Column(name = "reg_dtm", nullable = false)
    private LocalDateTime regDtm;

    @Column(name = "upd_id", length = 255)
    private String updId;

    @Column(name = "upd_dtm")
    private LocalDateTime updDtm;

}
