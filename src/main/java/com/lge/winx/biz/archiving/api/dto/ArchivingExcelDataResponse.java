package com.lge.winx.biz.archiving.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Archive 시점의 모든 데이터를 담는 DTO.
 * DB의 archiving.data 컬럼에 JSON으로 저장된다.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArchivingExcelDataResponse {

    private List<MeasureRow> measureTab;
    private List<PotentialRow> potentialTabKrw;
    private List<PotentialRow> potentialTabUsd;
    private List<PotentialRow> potentialTabEur;
    private List<TaskRow> taskTab;
    private List<FxRow> fxTab;
    private List<SubmissionRow> submissionTab;
    private List<MonthlySubmissionRow> monthlySubmissionTab;

    /**
     * Measure 탭 한 행 정보 (78개 컬럼 대응)
     */
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonPropertyOrder({
        "Measure ID", "Module", "Workstream", "Project", "Initiative", "Measure Name",
        "Legal Entity", "Department", "Measure Owner", "Start Year", "End Year",
        "Measure Type", "Frequency", "Customized",
        "Measure Description", "Assumption",
        "Module Leader", "Controller", "Implementation Level", "Status",
        "Creation Date", "Last update Date", "Submission Status", "Submission Date", "OH Account"
    })
    public static class MeasureRow {
        // 기본 정보 (Metadata & Hierarchy)
        @com.fasterxml.jackson.annotation.JsonProperty("Measure ID")
        private String measureId;     // Tracking ID
        @com.fasterxml.jackson.annotation.JsonProperty("Module")
        private String module;        // Module Name
        @com.fasterxml.jackson.annotation.JsonProperty("Workstream")
        private String workstream;    // Workstream Name
        @com.fasterxml.jackson.annotation.JsonProperty("Project")
        private String project;       // Project Name
        @com.fasterxml.jackson.annotation.JsonProperty("Initiative")
        private String initiative;    // Initiative Name
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Name")
        private String measureName;
        
        @com.fasterxml.jackson.annotation.JsonProperty("Legal Entity")
        private String legalEntity;
        @com.fasterxml.jackson.annotation.JsonProperty("Department")
        private String department;    // Cost Center
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Owner")
        private String measureOwner;
        @com.fasterxml.jackson.annotation.JsonProperty("Start Year")
        private Integer startYear;
        @com.fasterxml.jackson.annotation.JsonProperty("End Year")
        private Integer endYear;
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Type")
        private String measureType;
        @com.fasterxml.jackson.annotation.JsonProperty("Frequency")
        private String frequency;
        @com.fasterxml.jackson.annotation.JsonProperty("Customized")
        private String customized;    // Customized (Y/N)
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Description")
        private String measureDescription;
        @com.fasterxml.jackson.annotation.JsonProperty("Assumption")
        private String assumptionOfMeasure;
        @com.fasterxml.jackson.annotation.JsonProperty("Module Leader")
        private String moduleLeader;
        @com.fasterxml.jackson.annotation.JsonProperty("Controller")
        private String controller;    // Module Controller
        @com.fasterxml.jackson.annotation.JsonProperty("Implementation Level")
        private String implementationLevel;
        @com.fasterxml.jackson.annotation.JsonProperty("Status")
        private String status;        // Measure Status
        @com.fasterxml.jackson.annotation.JsonProperty("Creation Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime creationDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Last update Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime lastUpdateDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Status")
        private String submissionStatus; // Monthly Update Submission
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime submissionDate;
        @com.fasterxml.jackson.annotation.JsonProperty("OH Account")
        private String ohAccount;     // OH Account Name

    }

    /**
     * Potential 탭 한 행 정보 (61개 컬럼 대응)
     */
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonPropertyOrder({
        "Measure ID", "Module", "Workstream", "Project", "Initiative", "Measure",
        "Account(Large)", "Account(Medium)", "Input Currency"
    })
    public static class PotentialRow {
        @com.fasterxml.jackson.annotation.JsonProperty("Measure ID")
        private String measureId;
        @com.fasterxml.jackson.annotation.JsonProperty("Module")
        private String module;
        @com.fasterxml.jackson.annotation.JsonProperty("Workstream")
        private String workstream;
        @com.fasterxml.jackson.annotation.JsonProperty("Project")
        private String project;
        @com.fasterxml.jackson.annotation.JsonProperty("Initiative")
        private String initiative;
        @com.fasterxml.jackson.annotation.JsonProperty("Measure")
        private String measureName;
        @com.fasterxml.jackson.annotation.JsonProperty("Account(Large)")
        private String account1;
        @com.fasterxml.jackson.annotation.JsonProperty("Account(Medium)")
        private String account2;
        @com.fasterxml.jackson.annotation.JsonProperty("Input Currency")
        private String inputCurrency;

        @com.fasterxml.jackson.annotation.JsonIgnore
        @Builder.Default
        private Map<String, BigDecimal> monthlyData = new LinkedHashMap<>(); // key: "202601 (Plan)", etc.

        @com.fasterxml.jackson.annotation.JsonAnySetter
        public void setAny(String key, Object value) {
            if (value instanceof Number) {
                monthlyData.put(key, new BigDecimal(value.toString()));
            }
        }

        @com.fasterxml.jackson.annotation.JsonAnyGetter
        public Map<String, BigDecimal> getFlattenedMonthlyData() {
            return monthlyData != null ? monthlyData : new LinkedHashMap<>();
        }
    }

    /**
     * Task 탭 한 행 정보 (15개 컬럼 대응)
     */
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonPropertyOrder({
        "Measure ID", "Module", "Workstream", "Project", "Initiative", "Measure Name",
        "No.", "Action Plan", "Issues & Remarks", "Status",
        "Plan Start date", "Plan End date", "Act. Start date", "Act. End date"
    })
    public static class TaskRow {
        @com.fasterxml.jackson.annotation.JsonProperty("Measure ID")
        private String measureId;
        @com.fasterxml.jackson.annotation.JsonProperty("Module")
        private String module;
        @com.fasterxml.jackson.annotation.JsonProperty("Workstream")
        private String workstream;
        @com.fasterxml.jackson.annotation.JsonProperty("Project")
        private String project;       // Project
        @com.fasterxml.jackson.annotation.JsonProperty("Initiative")
        private String initiative;
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Name")
        private String measureName;
        @com.fasterxml.jackson.annotation.JsonProperty("No.")
        private Integer taskNo;       // No.
        @com.fasterxml.jackson.annotation.JsonProperty("Action Plan")
        private String actionPlan;
        @com.fasterxml.jackson.annotation.JsonProperty("Issues & Remarks")
        private String issuesRemarks;
        @com.fasterxml.jackson.annotation.JsonProperty("Status")
        private String taskStatus;
        @com.fasterxml.jackson.annotation.JsonProperty("Plan Start date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate planStartDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Plan End date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate planEndDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Act. Start date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate actStartDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Act. End date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "yyyy-MM-dd")
        private LocalDate actEndDate;
    }

    /**
     * Submission 탭 한 행 정보 (17개 컬럼 대응)
     */
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonPropertyOrder({
        "Measure ID", "Module", "Workstream", "Project", "Initiative", "Measure Name",
        "Legal Entity", "Department", "Measure Owner", "Implementation Level",
        "Approved Date", "Submission Status", "Submission Date", "Comment",
        "Task", "Potential", "Last Update Date"
    })
    public static class SubmissionRow {
        @com.fasterxml.jackson.annotation.JsonProperty("Measure ID")
        private String measureId;
        @com.fasterxml.jackson.annotation.JsonProperty("Module")
        private String module;
        @com.fasterxml.jackson.annotation.JsonProperty("Workstream")
        private String workstream;
        @com.fasterxml.jackson.annotation.JsonProperty("Project")
        private String project;
        @com.fasterxml.jackson.annotation.JsonProperty("Initiative")
        private String initiative;
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Name")
        private String measureName;
        @com.fasterxml.jackson.annotation.JsonProperty("Legal Entity")
        private String legalEntity;
        @com.fasterxml.jackson.annotation.JsonProperty("Department")
        private String department;
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Owner")
        private String measureOwner;
        @com.fasterxml.jackson.annotation.JsonProperty("Implementation Level")
        private String implementationLevel;
        @com.fasterxml.jackson.annotation.JsonProperty("Approved Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime approvedDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Status")
        private String submissionStatus;
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime submissionDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Comment")
        private String comment;
        @com.fasterxml.jackson.annotation.JsonProperty("Task")
        private Integer task;
        @com.fasterxml.jackson.annotation.JsonProperty("Potential")
        private Integer potential;
        @com.fasterxml.jackson.annotation.JsonProperty("Last Update Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime lastUpdateDate;
    }

    /**
     * FX 탭 한 행 정보 (exchange_rate 테이블의 연도별 월별 환율)
     */
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonPropertyOrder({
        "From Currency", "To Currency", "Exchange Type",
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    })
    public static class FxRow {
        @com.fasterxml.jackson.annotation.JsonProperty("From Currency")
        private String fromCurrency;
        @com.fasterxml.jackson.annotation.JsonProperty("To Currency")
        private String toCurrency;
        @com.fasterxml.jackson.annotation.JsonProperty("Exchange Type")
        private String exchangeType;
        @com.fasterxml.jackson.annotation.JsonProperty("Jan")
        private BigDecimal jan;
        @com.fasterxml.jackson.annotation.JsonProperty("Feb")
        private BigDecimal feb;
        @com.fasterxml.jackson.annotation.JsonProperty("Mar")
        private BigDecimal mar;
        @com.fasterxml.jackson.annotation.JsonProperty("Apr")
        private BigDecimal apr;
        @com.fasterxml.jackson.annotation.JsonProperty("May")
        private BigDecimal may;
        @com.fasterxml.jackson.annotation.JsonProperty("Jun")
        private BigDecimal jun;
        @com.fasterxml.jackson.annotation.JsonProperty("Jul")
        private BigDecimal jul;
        @com.fasterxml.jackson.annotation.JsonProperty("Aug")
        private BigDecimal aug;
        @com.fasterxml.jackson.annotation.JsonProperty("Sep")
        private BigDecimal sep;
        @com.fasterxml.jackson.annotation.JsonProperty("Oct")
        private BigDecimal oct;
        @com.fasterxml.jackson.annotation.JsonProperty("Nov")
        private BigDecimal nov;
        @com.fasterxml.jackson.annotation.JsonProperty("Dec")
        private BigDecimal dec;
    }

    /**
     * Monthly Update Submission 탭 한 행 정보 (flat 구조)
     * SubmissionMonitoringSubmissionPageResponse.Item의 중첩 구조를 풀어서 저장한다.
     */
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonPropertyOrder({
        "Measure ID", "Module", "Workstream", "Project", "Initiative", "Measure Name",
        "Legal Entity", "Department", "Measure Owner", "Current IL", "IL Approved Date",
        "Submission Status", "Submission Date", "Comment",
        "Task", "Potential", "Last Update Date", "Approval In Progress"
    })
    public static class MonthlySubmissionRow {
        @com.fasterxml.jackson.annotation.JsonProperty("Measure ID")
        private String measureId;
        @com.fasterxml.jackson.annotation.JsonProperty("Module")
        private String moduleName;
        @com.fasterxml.jackson.annotation.JsonProperty("Workstream")
        private String workstreamName;
        @com.fasterxml.jackson.annotation.JsonProperty("Project")
        private String project;
        @com.fasterxml.jackson.annotation.JsonProperty("Initiative")
        private String initiative;
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Name")
        private String measureName;
        @com.fasterxml.jackson.annotation.JsonProperty("Legal Entity")
        private String legalEntity;
        @com.fasterxml.jackson.annotation.JsonProperty("Department")
        private String departmentName;
        @com.fasterxml.jackson.annotation.JsonProperty("Measure Owner")
        private String measureOwnerName;
        @com.fasterxml.jackson.annotation.JsonProperty("Current IL")
        private String currentIl;
        @com.fasterxml.jackson.annotation.JsonProperty("IL Approved Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime ilApprovedDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Status")
        private String submissionStatus;
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime submissionDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Comment")
        private String comment;
        @com.fasterxml.jackson.annotation.JsonProperty("Task")
        private String taskUpdatedYn;
        @com.fasterxml.jackson.annotation.JsonProperty("Potential")
        private String potentialUpdatedYn;
        @com.fasterxml.jackson.annotation.JsonProperty("Last Update Date")
        @com.fasterxml.jackson.annotation.JsonFormat(pattern = "M/d/yy H:mm")
        private LocalDateTime lastUpdateDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Approval In Progress")
        private String approvalInProgress;
    }
}
