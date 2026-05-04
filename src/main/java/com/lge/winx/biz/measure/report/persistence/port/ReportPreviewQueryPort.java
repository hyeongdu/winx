package com.lge.winx.biz.measure.report.persistence.port;

import com.lge.winx.biz.measure.report.api.dto.ReportPreviewRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public interface ReportPreviewQueryPort {

    ReportPreviewRawData findPreviewData(ReportPreviewRequest request, Long viewerMemberId);

    record ReportPreviewRawData(
            List<MeasureBaseRow> measures,
            List<TaskRow> tasks,
            List<PotentialAmountRow> planAmounts,
            List<PotentialAmountRow> actFcAmounts) {
    }

    record MeasureBaseRow(
            Long nodeMeasureId,
            String measureId,
            String moduleName,
            String workstreamName,
            String projectName,
            String initiativeName,
            String measureName,
            String legalEntityName,
            String departmentName,
            String measureOwnerName,
            Integer startYear,
            Integer endYear,
            String measureTypeName,
            String frequencyName,
            String customizedName,
            String implementationLevelName,
            String statusName,
            LocalDateTime creationDate,
            LocalDateTime approvedDate,
            LocalDateTime lastUpdateDate,
            LocalDateTime submissionDate,
            String measureDescription,
            String assumptionOfMeasure,
            String moduleLeaderName,
            String controllerName,
            String ohAccountName,
            String inputCurrencyCode) {
    }

    record TaskRow(
            Long nodeMeasureId,
            Integer taskNo,
            String actionPlan,
            String issuesAndRemarks,
            String taskStatusName,
            LocalDate startDatePlan,
            LocalDate endDatePlan,
            LocalDate startDateActFc,
            LocalDate endDateActFc) {
    }

    record PotentialAmountRow(
            Long nodeMeasureId,
            String accountKey,
            String accountLargeCode,
            String accountLargeName,
            String accountMediumName,
            String sourceCurrencyCode,
            Integer year,
            BigDecimal jan,
            BigDecimal feb,
            BigDecimal mar,
            BigDecimal apr,
            BigDecimal may,
            BigDecimal jun,
            BigDecimal jul,
            BigDecimal aug,
            BigDecimal sep,
            BigDecimal oct,
            BigDecimal nov,
            BigDecimal dec,
            LocalDateTime updDtm) {
    }

}
