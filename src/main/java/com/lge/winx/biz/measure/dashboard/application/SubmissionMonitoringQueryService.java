package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringModuleSummaryResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionExcelResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionPageResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionStatus;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.SubmissionMonitoringQueryPort;
import com.lge.winx.biz.syslog.application.port.SubmissionMonitoringExcelDownloadSystemLogUseCase;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.paging.PageSortUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SubmissionMonitoringQueryService implements SubmissionMonitoringQueryUseCase {

    private static final List<String> ALLOWED_SUBMISSION_SORT_FIELDS = List.of(
            "trackingId",
            "moduleName",
            "workstreamName",
            "measureName",
            "departmentName",
            "measureOwnerName",
            "currentIl",
            "ilApprovedDate",
            "submissionStatus",
            "submissionDate",
            "lastUpdateDate",
            "isApprovalInProgress");

    private final SubmissionMonitoringQueryPort submissionMonitoringQueryPort;
    private final SubmissionMonitoringExcelDownloadSystemLogUseCase submissionMonitoringExcelDownloadSystemLogUseCase;

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'SUBMISSION_MONITORING_VIEW')")
    public SubmissionMonitoringModuleSummaryResponse getModuleSummary(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int year = now.getYear();
        int month = now.getMonthValue();

        List<SubmissionMonitoringQueryPort.ActiveModuleRow> activeModules =
                submissionMonitoringQueryPort.findActiveModules(businessId);
        List<SubmissionMonitoringQueryPort.ModuleRequiredCountRow> requiredRows =
                submissionMonitoringQueryPort.findModuleRequiredCounts(businessId);
        List<SubmissionMonitoringQueryPort.ModuleSubmittedCountRow> submittedRows =
                submissionMonitoringQueryPort.findModuleSubmittedCounts(businessId, year, month);

        Map<Long, Long> submittedCountByModule = new HashMap<>();
        for (SubmissionMonitoringQueryPort.ModuleSubmittedCountRow row : submittedRows) {
            submittedCountByModule.put(row.getModuleId(), row.getSubmittedCount());
        }

        Map<Long, SubmissionMonitoringQueryPort.ModuleRequiredCountRow> requiredByModule = new HashMap<>();
        for (SubmissionMonitoringQueryPort.ModuleRequiredCountRow row : requiredRows) {
            requiredByModule.put(row.getModuleId(), row);
        }

        List<SubmissionMonitoringModuleSummaryResponse.ModuleItem> moduleItems = activeModules.stream()
                .map(module -> {
                    SubmissionMonitoringQueryPort.ModuleRequiredCountRow required = requiredByModule.get(module.getModuleId());
                    long requiredCount = required == null ? 0L : required.getRequiredCount();
                    long submittedCount = submittedCountByModule.getOrDefault(module.getModuleId(), 0L);
                    return SubmissionMonitoringModuleSummaryResponse.ModuleItem.of(
                            module.getModuleId(),
                            module.getModuleName(),
                            requiredCount,
                            submittedCount,
                            rate(submittedCount, requiredCount));
                })
                .toList();

        moduleItems = sortModuleItems(moduleItems);

        long totalRequired = moduleItems.stream()
                .map(SubmissionMonitoringModuleSummaryResponse.ModuleItem::getRequiredSubmissionCount)
                .mapToLong(Long::longValue)
                .sum();
        long totalSubmitted = moduleItems.stream()
                .map(SubmissionMonitoringModuleSummaryResponse.ModuleItem::getSubmittedCount)
                .mapToLong(Long::longValue)
                .sum();

        SubmissionMonitoringModuleSummaryResponse.Scope scope =
                SubmissionMonitoringModuleSummaryResponse.Scope.of(businessId, year, month);
        SubmissionMonitoringModuleSummaryResponse.Total total =
                SubmissionMonitoringModuleSummaryResponse.Total.of(
                        moduleItems.size(),
                        totalRequired,
                        totalSubmitted,
                        rate(totalSubmitted, totalRequired));

        return SubmissionMonitoringModuleSummaryResponse.of(
                now.toOffsetDateTime(),
                scope,
                total,
                moduleItems);
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#reqDto.businessId, 'SUBMISSION_MONITORING_VIEW')")
    public SubmissionMonitoringSubmissionPageResponse getSubmissions(
            SubmissionMonitoringSubmissionRequest reqDto,
            Pageable pageable) {
        Pageable resolvedPageable = resolvePageable(pageable);
        SubmissionQueryContext context = buildSubmissionQueryContext(reqDto, resolvedPageable.getSort());

        SubmissionMonitoringQueryPort.SubmissionPageResult pageResult =
                submissionMonitoringQueryPort.findSubmissionPage(
                        context.searchQuery(),
                        context.year(),
                        context.month(),
                        context.hasDeadline(),
                        context.deadlinePassed(),
                        resolvedPageable);

        List<SubmissionMonitoringSubmissionPageResponse.Item> items =
                toItems(pageResult.getRows(), context.hasDeadline(), context.deadlinePassed());

        SubmissionMonitoringSubmissionPageResponse.Scope scope = SubmissionMonitoringSubmissionPageResponse.Scope.of(
                context.businessId(),
                context.year(),
                context.month(),
                reqDto.getSubmissionStatus(),
                reqDto.getModuleId(),
                reqDto.getWorkstreamId(),
                reqDto.getProjectId(),
                reqDto.getInitiativeId(),
                reqDto.getMeasureId(),
                context.normalizedKeyword());

        int pageSize = resolvedPageable.getPageSize();
        long total = pageResult.getTotalCount();
        SubmissionMonitoringSubmissionPageResponse.Page page = SubmissionMonitoringSubmissionPageResponse.Page.of(
                resolvedPageable.getPageNumber(),
                pageSize,
                total,
                pageSize <= 0 ? 0 : (int) Math.ceil((double) total / pageSize));

        return SubmissionMonitoringSubmissionPageResponse.of(
                context.now().toOffsetDateTime(),
                scope,
                page,
                items);
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#reqDto.businessId, 'SUBMISSION_MONITORING_EXCEL_DOWNLOAD')")
    public SubmissionMonitoringSubmissionExcelResponse getSubmissionsExcel(
            SubmissionMonitoringSubmissionRequest reqDto,
            Pageable pageable) {
        Sort resolvedSort = resolveSort(pageable);
        SubmissionQueryContext context = buildSubmissionQueryContext(reqDto, resolvedSort);

        List<SubmissionMonitoringQueryPort.SubmissionRow> rows = submissionMonitoringQueryPort.findSubmissionList(
                context.searchQuery(),
                context.year(),
                context.month(),
                context.hasDeadline(),
                context.deadlinePassed(),
                resolvedSort);

        List<SubmissionMonitoringSubmissionPageResponse.Item> items =
                toItems(rows, context.hasDeadline(), context.deadlinePassed());

        SubmissionMonitoringSubmissionExcelResponse.Scope scope = SubmissionMonitoringSubmissionExcelResponse.Scope.of(
                context.businessId(),
                context.year(),
                context.month(),
                reqDto.getSubmissionStatus(),
                reqDto.getModuleId(),
                reqDto.getWorkstreamId(),
                reqDto.getProjectId(),
                reqDto.getInitiativeId(),
                reqDto.getMeasureId(),
                context.normalizedKeyword());

        submissionMonitoringExcelDownloadSystemLogUseCase.save(context.businessId());

        return SubmissionMonitoringSubmissionExcelResponse.of(
                context.now().toOffsetDateTime(),
                scope,
                (long) items.size(),
                items);
    }

    private SubmissionQueryContext buildSubmissionQueryContext(
            SubmissionMonitoringSubmissionRequest reqDto,
            Sort sort) {
        if (reqDto == null || reqDto.getBusinessId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        PageSortUtil.validateSort(PageRequest.of(0, 1, sort), ALLOWED_SUBMISSION_SORT_FIELDS);

        Long businessId = reqDto.getBusinessId();
        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int year = now.getYear();
        int month = now.getMonthValue();

        SubmissionMonitoringQueryPort.DeadlineSettingRow deadline =
                submissionMonitoringQueryPort.findEffectiveDeadline(businessId, year, month);
        boolean hasDeadline = deadline != null && deadline.getDay() != null && deadline.getTime() != null;
        boolean deadlinePassed = hasDeadline && isDeadlinePassed(year, month, deadline, now.toLocalDateTime());
        String normalizedKeyword = normalizeKeyword(reqDto.getKeyword());

        SubmissionMonitoringQueryPort.SubmissionSearchQuery searchQuery = new SubmissionMonitoringQueryPort.SubmissionSearchQuery(
                businessId,
                reqDto.getSubmissionStatus(),
                reqDto.getModuleId(),
                reqDto.getWorkstreamId(),
                reqDto.getProjectId(),
                reqDto.getInitiativeId(),
                reqDto.getMeasureId(),
                normalizedKeyword);

        return new SubmissionQueryContext(
                businessId,
                now,
                year,
                month,
                hasDeadline,
                deadlinePassed,
                normalizedKeyword,
                searchQuery);
    }

    private List<SubmissionMonitoringSubmissionPageResponse.Item> toItems(
            List<SubmissionMonitoringQueryPort.SubmissionRow> rows,
            boolean hasDeadline,
            boolean deadlinePassed) {
        return rows.stream()
                .map(row -> toItem(row, hasDeadline, deadlinePassed))
                .toList();
    }

    private SubmissionMonitoringSubmissionPageResponse.Item toItem(
            SubmissionMonitoringQueryPort.SubmissionRow row,
            boolean hasDeadline,
            boolean deadlinePassed) {
        SubmissionStatus status = resolveStatus(row.isSubmitted(), hasDeadline, deadlinePassed);
        LocalDateTime lastUpdateDate = maxDateTime(row.getTaskLastUpdateDate(), row.getPotentialLastUpdateDate());

        SubmissionMonitoringSubmissionPageResponse.Status statusDto = new SubmissionMonitoringSubmissionPageResponse.Status();
        statusDto.setCode(status.name());
        statusDto.setLabel(status.getLabel());

        SubmissionMonitoringSubmissionPageResponse.Submission submission =
                new SubmissionMonitoringSubmissionPageResponse.Submission();
        submission.setStatus(statusDto);
        submission.setSubmissionDate(row.getSubmissionDate());

        SubmissionMonitoringSubmissionPageResponse.UpdateStatus updateStatus =
                new SubmissionMonitoringSubmissionPageResponse.UpdateStatus();
        updateStatus.setTaskUpdatedYn(resolveUpdatedAfterSubmissionYn(row.getTaskLastUpdateDate(), row.getSubmissionRegDtm()));
        updateStatus.setPotentialUpdatedYn(resolveUpdatedAfterSubmissionYn(row.getPotentialLastUpdateDate(), row.getSubmissionRegDtm()));
        updateStatus.setLastUpdateDate(lastUpdateDate);
        updateStatus.setComment(row.getComment());

        SubmissionMonitoringSubmissionPageResponse.Item item = new SubmissionMonitoringSubmissionPageResponse.Item();
        item.setNodeMeasureId(row.getNodeMeasureId());
        item.setTrackingId(row.getTrackingId());
        item.setModuleName(row.getModuleName());
        item.setWorkstreamName(row.getWorkstreamName());
        item.setMeasureName(row.getMeasureName());
        item.setDepartmentName(row.getDepartmentName());
        item.setMeasureOwnerName(row.getMeasureOwnerName());
        item.setCurrentIl(toGateLevel(row.getCurrentIlCode()));
        item.setIlApprovedDate(row.getIlApprovedDateTime() == null ? null : row.getIlApprovedDateTime().toLocalDate());
        item.setSubmission(submission);
        item.setUpdateStatus(updateStatus);
        item.setApprovalInProgress(row.isApprovalInProgress());
        return item;
    }

    private Pageable resolvePageable(Pageable pageable) {
        if (pageable == null) {
            return PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "trackingId"));
        }
        if (pageable.getSort().isUnsorted()) {
            return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(),
                    Sort.by(Sort.Direction.ASC, "trackingId"));
        }
        return pageable;
    }

    private Sort resolveSort(Pageable pageable) {
        if (pageable == null || pageable.getSort().isUnsorted()) {
            return Sort.by(Sort.Direction.ASC, "trackingId");
        }
        return pageable.getSort();
    }

    private String normalizeKeyword(String keyword) {
        if (keyword == null || keyword.trim().isBlank()) {
            return null;
        }
        return keyword.trim();
    }

    private boolean isDeadlinePassed(
            int year,
            int month,
            SubmissionMonitoringQueryPort.DeadlineSettingRow deadline,
            LocalDateTime now) {
        YearMonth yearMonth = YearMonth.of(year, month);
        int day = Math.max(1, Math.min(deadline.getDay(), yearMonth.lengthOfMonth()));
        LocalDateTime deadlineAt = LocalDate.of(year, month, day).atTime(deadline.getTime());
        return !now.isBefore(deadlineAt);
    }

    private SubmissionStatus resolveStatus(boolean submitted, boolean hasDeadline, boolean deadlinePassed) {
        if (submitted) {
            return SubmissionStatus.SUBMITTED;
        }
        if (!hasDeadline || !deadlinePassed) {
            return SubmissionStatus.PENDING;
        }
        return SubmissionStatus.NOT_SUBMITTED;
    }

    private String resolveUpdatedAfterSubmissionYn(LocalDateTime lastUpdateDate, LocalDateTime submissionRegDtm) {
        if (lastUpdateDate == null) {
            return "N";
        }
        if (submissionRegDtm == null) {
            return "Y";
        }
        return lastUpdateDate.isAfter(submissionRegDtm) ? "Y" : "N";
    }

    private LocalDateTime maxDateTime(LocalDateTime a, LocalDateTime b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.isAfter(b) ? a : b;
    }

    private String toGateLevel(String measureLevelCode) {
        if (measureLevelCode == null || measureLevelCode.isBlank()) {
            return null;
        }
        try {
            return MeasureLevelCode.fromCode(measureLevelCode).getGateLevelName();
        } catch (IllegalArgumentException e) {
            log.warn("Unknown measure level code in submission monitoring: {}", measureLevelCode);
            return measureLevelCode;
        }
    }

    private BigDecimal rate(long numerator, long denominator) {
        if (denominator <= 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(numerator)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 1, RoundingMode.HALF_UP);
    }

    private List<SubmissionMonitoringModuleSummaryResponse.ModuleItem> sortModuleItems(
            List<SubmissionMonitoringModuleSummaryResponse.ModuleItem> items) {
        return items.stream()
                .sorted((a, b) -> {
                    int rateCompare = nullSafeCompare(b.getSubmissionRate(), a.getSubmissionRate());
                    if (rateCompare != 0) {
                        return rateCompare;
                    }
                    return nullSafeCompare(a.getModuleId(), b.getModuleId());
                })
                .toList();
    }

    private <T extends Comparable<T>> int nullSafeCompare(T a, T b) {
        if (a == null && b == null) {
            return 0;
        }
        if (a == null) {
            return 1;
        }
        if (b == null) {
            return -1;
        }
        return a.compareTo(b);
    }

    private record SubmissionQueryContext(
            Long businessId,
            ZonedDateTime now,
            int year,
            int month,
            boolean hasDeadline,
            boolean deadlinePassed,
            String normalizedKeyword,
            SubmissionMonitoringQueryPort.SubmissionSearchQuery searchQuery) {
    }
}
