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
    private List<PotentialRow> potentialTab;
    private List<TaskRow> taskTab;
    private List<SubmissionRow> submissionTab;

    /**
     * Measure 탭 한 행 정보 (78개 컬럼 대응)
     */
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonPropertyOrder({
        "Measure ID", "Module", "Workstream", "Project", "Initiative", "Measure Name",
        "Legal Entity", "Department", "Measure Owner", "Start Year", "End Year",
        "Measure Type", "Frequency", "Customized", "Signal 1", "Signal 2",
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
        @com.fasterxml.jackson.annotation.JsonProperty("Signal 1")
        private String signal1;       // Signal 1
        @com.fasterxml.jackson.annotation.JsonProperty("Signal 2")
        private String signal2;       // Signal 2
        @com.fasterxml.jackson.annotation.JsonProperty("Module Leader")
        private String moduleLeader;
        @com.fasterxml.jackson.annotation.JsonProperty("Controller")
        private String controller;    // Module Controller
        @com.fasterxml.jackson.annotation.JsonProperty("Implementation Level")
        private String implementationLevel;
        @com.fasterxml.jackson.annotation.JsonProperty("Status")
        private String status;        // Measure Status
        @com.fasterxml.jackson.annotation.JsonProperty("Creation Date")
        private LocalDateTime creationDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Last update Date")
        private LocalDateTime lastUpdateDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Status")
        private String submissionStatus; // Monthly Update Submission
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Date")
        private LocalDateTime submissionDate;
        @com.fasterxml.jackson.annotation.JsonProperty("OH Account")
        private String ohAccount;     // OH Account Name

        // Potential (Plan/ActFC) 데이터는 Dynamic하게 합쳐서 내보내거나, 
        // 엑셀 툴에서 Map 구조를 지원하지 않는 경우를 위해 별도 처리 필요함.
        // 여기서는 일단 @JsonIgnore 처리하고, 합쳐서 Flattening 하는 방식 고려.
        @com.fasterxml.jackson.annotation.JsonIgnore
        @Builder.Default
        private Map<String, BigDecimal> monthlyPlan = new LinkedHashMap<>();
        
        @com.fasterxml.jackson.annotation.JsonIgnore
        @Builder.Default
        private Map<String, BigDecimal> monthlyActFc = new LinkedHashMap<>();

        @com.fasterxml.jackson.annotation.JsonAnySetter
        public void setAny(String key, Object value) {
            if (value == null) return;
            BigDecimal val;
            try {
                val = new BigDecimal(value.toString());
            } catch (Exception e) {
                return;
            }
            
            if (key.endsWith("(Plan)")) {
                String originalKey = key.substring(0, key.lastIndexOf("(Plan)")).trim();
                monthlyPlan.put(originalKey, val);
            } else if (key.endsWith("(Act/FC)")) {
                String originalKey = key.substring(0, key.lastIndexOf("(Act/FC)")).trim();
                monthlyActFc.put(originalKey, val);
            }
        }

        @com.fasterxml.jackson.annotation.JsonAnyGetter
        public Map<String, BigDecimal> getFinancialData() {
            Map<String, BigDecimal> combined = new LinkedHashMap<>();
            if (monthlyPlan != null) {
                // Key format: "Y2026 (Plan)", "202601 (Plan)"...
                monthlyPlan.forEach((k, v) -> combined.put(k + " (Plan)", v));
            }
            if (monthlyActFc != null) {
                // Key format: "Y2026 (Act/FC)", "202601 (Act/FC)"...
                monthlyActFc.forEach((k, v) -> combined.put(k + " (Act/FC)", v));
            }
            return combined;
        }
    }

    /**
     * Potential 탭 한 행 정보 (61개 컬럼 대응)
     */
    @Getter @Setter @Builder @NoArgsConstructor @AllArgsConstructor
    @com.fasterxml.jackson.annotation.JsonPropertyOrder({
        "Measure ID", "Module", "Workstream", "Project", "Initiative", "Measure",
        "Account 1", "Account 2", "Input Currency"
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
        @com.fasterxml.jackson.annotation.JsonProperty("Account 1")
        private String account1;
        @com.fasterxml.jackson.annotation.JsonProperty("Account 2")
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
        private LocalDate planStartDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Plan End date")
        private LocalDate planEndDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Act. Start date")
        private LocalDate actStartDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Act. End date")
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
        private LocalDateTime approvedDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Status")
        private String submissionStatus;
        @com.fasterxml.jackson.annotation.JsonProperty("Submission Date")
        private LocalDateTime submissionDate;
        @com.fasterxml.jackson.annotation.JsonProperty("Comment")
        private String comment;
        @com.fasterxml.jackson.annotation.JsonProperty("Task")
        private Integer task;
        @com.fasterxml.jackson.annotation.JsonProperty("Potential")
        private Integer potential;
        @com.fasterxml.jackson.annotation.JsonProperty("Last Update Date")
        private LocalDateTime lastUpdateDate;
    }
}
