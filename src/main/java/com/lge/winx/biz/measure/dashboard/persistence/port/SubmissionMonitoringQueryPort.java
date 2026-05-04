package com.lge.winx.biz.measure.dashboard.persistence.port;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionStatus;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

public interface SubmissionMonitoringQueryPort {

    List<ActiveModuleRow> findActiveModules(Long businessId);

    List<ModuleRequiredCountRow> findModuleRequiredCounts(Long businessId);

    List<ModuleSubmittedCountRow> findModuleSubmittedCounts(Long businessId, int year, int month);

    SubmissionPageResult findSubmissionPage(
            SubmissionSearchQuery query,
            int year,
            int month,
            Pageable pageable,
            String lang);

    List<SubmissionRow> findSubmissionList(
            SubmissionSearchQuery query,
            int year,
            int month,
            Sort sort,
            String lang);

    TotalSubmissionStatusRow findTotalSubmissionStatus(Long businessId, int year, int month);

    final class TotalSubmissionStatusRow {
        private final Long requiredCount;
        private final Long submittedCount;

        public TotalSubmissionStatusRow(Long requiredCount, Long submittedCount) {
            this.requiredCount = requiredCount;
            this.submittedCount = submittedCount;
        }

        public Long getRequiredCount() { return requiredCount; }

        public Long getSubmittedCount() { return submittedCount; }

        public BigDecimal getRate() {
            if (requiredCount == null || requiredCount == 0L) {
                return BigDecimal.ZERO;
            }
            long submitted = submittedCount == null ? 0L : submittedCount;
            return BigDecimal.valueOf(submitted)
                    .multiply(BigDecimal.valueOf(100))
                    .divide(BigDecimal.valueOf(requiredCount), 1, RoundingMode.HALF_UP);
        }
    }

    final class ModuleRequiredCountRow {
        private final Long moduleId;
        private final String moduleName;
        private final Long requiredCount;

        public ModuleRequiredCountRow(Long moduleId, String moduleName, Long requiredCount) {
            this.moduleId = moduleId;
            this.moduleName = moduleName;
            this.requiredCount = requiredCount;
        }

        public Long getModuleId() { return moduleId; }

        public String getModuleName() { return moduleName; }

        public Long getRequiredCount() { return requiredCount; }
    }

    final class ActiveModuleRow {
        private final Long moduleId;
        private final String moduleName;

        public ActiveModuleRow(Long moduleId, String moduleName) {
            this.moduleId = moduleId;
            this.moduleName = moduleName;
        }

        public Long getModuleId() { return moduleId; }

        public String getModuleName() { return moduleName; }
    }

    final class ModuleSubmittedCountRow {
        private final Long moduleId;
        private final Long submittedCount;

        public ModuleSubmittedCountRow(Long moduleId, Long submittedCount) {
            this.moduleId = moduleId;
            this.submittedCount = submittedCount;
        }

        public Long getModuleId() { return moduleId; }

        public Long getSubmittedCount() { return submittedCount; }
    }

    final class SubmissionSearchQuery {
        private final Long businessId;
        private final SubmissionStatus submissionStatus;
        private final Long moduleId;
        private final Long workstreamId;
        private final Long projectId;
        private final Long initiativeId;
        private final Long measureId;
        private final String keyword;
        private final List<Long> keywordOwnerIds;

        public SubmissionSearchQuery(
                Long businessId,
                SubmissionStatus submissionStatus,
                Long moduleId,
                Long workstreamId,
                Long projectId,
                Long initiativeId,
                Long measureId,
                String keyword,
                List<Long> keywordOwnerIds) {
            this.businessId = businessId;
            this.submissionStatus = submissionStatus;
            this.moduleId = moduleId;
            this.workstreamId = workstreamId;
            this.projectId = projectId;
            this.initiativeId = initiativeId;
            this.measureId = measureId;
            this.keyword = keyword;
            this.keywordOwnerIds = keywordOwnerIds;
        }

        public Long getBusinessId() { return businessId; }

        public SubmissionStatus getSubmissionStatus() { return submissionStatus; }

        public Long getModuleId() { return moduleId; }

        public Long getWorkstreamId() { return workstreamId; }

        public Long getProjectId() { return projectId; }

        public Long getInitiativeId() { return initiativeId; }

        public Long getMeasureId() { return measureId; }

        public String getKeyword() { return keyword; }

        public List<Long> getKeywordOwnerIds() { return keywordOwnerIds; }
    }

    final class SubmissionPageResult {
        private final long totalCount;
        private final List<SubmissionRow> rows;

        public SubmissionPageResult(long totalCount, List<SubmissionRow> rows) {
            this.totalCount = totalCount;
            this.rows = rows;
        }

        public long getTotalCount() { return totalCount; }

        public List<SubmissionRow> getRows() { return rows; }
    }

    final class SubmissionRow {
        private final Long nodeMeasureId;
        private final String trackingId;
        private final String moduleName;
        private final String workstreamName;
        private final String measureName;
        private final String departmentName;
        private final Long measureOwnerId;
        private final String measureOwnerName;
        private final String currentIlCode;
        private final LocalDateTime ilApprovedDateTime;
        private final boolean submitted;
        private final LocalDateTime submissionDate;
        private final LocalDateTime submissionRegDtm;
        private final String comment;
        private final LocalDateTime taskLastUpdateDate;
        private final LocalDateTime potentialLastUpdateDate;
        private final boolean approvalInProgress;
        private final Boolean isSecure;

        public SubmissionRow(
                Long nodeMeasureId,
                String trackingId,
                String moduleName,
                String workstreamName,
                String measureName,
                String departmentName,
                Long measureOwnerId,
                String measureOwnerName,
                String currentIlCode,
                LocalDateTime ilApprovedDateTime,
                boolean submitted,
                LocalDateTime submissionDate,
                LocalDateTime submissionRegDtm,
                String comment,
                LocalDateTime taskLastUpdateDate,
                LocalDateTime potentialLastUpdateDate,
                boolean approvalInProgress,
                Boolean isSecure) {
            this.nodeMeasureId = nodeMeasureId;
            this.trackingId = trackingId;
            this.moduleName = moduleName;
            this.workstreamName = workstreamName;
            this.measureName = measureName;
            this.departmentName = departmentName;
            this.measureOwnerId = measureOwnerId;
            this.measureOwnerName = measureOwnerName;
            this.currentIlCode = currentIlCode;
            this.ilApprovedDateTime = ilApprovedDateTime;
            this.submitted = submitted;
            this.submissionDate = submissionDate;
            this.submissionRegDtm = submissionRegDtm;
            this.comment = comment;
            this.taskLastUpdateDate = taskLastUpdateDate;
            this.potentialLastUpdateDate = potentialLastUpdateDate;
            this.approvalInProgress = approvalInProgress;
            this.isSecure = isSecure;
        }

        public Long getNodeMeasureId() { return nodeMeasureId; }

        public String getTrackingId() { return trackingId; }

        public String getModuleName() { return moduleName; }

        public String getWorkstreamName() { return workstreamName; }

        public String getMeasureName() { return measureName; }

        public String getDepartmentName() { return departmentName; }

        public Long getMeasureOwnerId() { return measureOwnerId; }

        public String getMeasureOwnerName() { return measureOwnerName; }

        public String getCurrentIlCode() { return currentIlCode; }

        public LocalDateTime getIlApprovedDateTime() { return ilApprovedDateTime; }

        public boolean isSubmitted() { return submitted; }

        public LocalDateTime getSubmissionDate() { return submissionDate; }

        public LocalDateTime getSubmissionRegDtm() { return submissionRegDtm; }

        public String getComment() { return comment; }

        public LocalDateTime getTaskLastUpdateDate() { return taskLastUpdateDate; }

        public LocalDateTime getPotentialLastUpdateDate() { return potentialLastUpdateDate; }

        public boolean isApprovalInProgress() { return approvalInProgress; }

        public Boolean getIsSecure() {
            return isSecure;
        }
    }
}
