package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.account.user.application.port.UserExistenceUseCase;
import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.account.user.persistence.port.UserQueryPort;
import com.lge.winx.common.application.port.ComCodeQueryUseCase;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringModuleSummaryResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionExcelResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionPageResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringTotalStatusResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionStatus;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.SubmissionMonitoringQueryPort;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineQueryUseCase;
import com.lge.winx.biz.measure.submission.application.port.SubmissionEffectiveDeadlineResult;
import com.lge.winx.biz.syslog.application.port.SubmissionMonitoringExcelDownloadSystemLogUseCase;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import com.lge.winx.shared.paging.PageSortUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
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
            "currentIl",
            "ilApprovedDate",
            "submissionStatus",
            "submissionDate",
            "lastUpdateDate",
            "isApprovalInProgress");

    private final SubmissionMonitoringQueryPort submissionMonitoringQueryPort;
    private final UserQueryPort userQueryPort;
    private final UserExistenceUseCase userExistenceUseCase;
    private final SubmissionMonitoringExcelDownloadSystemLogUseCase submissionMonitoringExcelDownloadSystemLogUseCase;
    private final SubmissionEffectiveDeadlineQueryUseCase submissionEffectiveDeadlineQueryUseCase;
    private final ComCodeQueryUseCase comCodeQueryUseCase;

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
            Pageable pageable,
            String lang) {
        Pageable resolvedPageable = resolvePageable(pageable);
        SubmissionQueryContext context = buildSubmissionQueryContext(reqDto, resolvedPageable.getSort());

        SubmissionMonitoringQueryPort.SubmissionPageResult pageResult =
                submissionMonitoringQueryPort.findSubmissionPage(
                        context.searchQuery(),
                        context.year(),
                        context.month(),
                        resolvedPageable,
                        lang);

        List<SubmissionMonitoringSubmissionPageResponse.Item> items =
                toItems(pageResult.getRows(), lang, context.year(), context.month());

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
                context.mailReminderAvailable(),
                page,
                items);
    }

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#reqDto.businessId, 'SUBMISSION_MONITORING_EXCEL_DOWNLOAD')")
    public SubmissionMonitoringSubmissionExcelResponse getSubmissionsExcel(
            SubmissionMonitoringSubmissionRequest reqDto,
            Pageable pageable,
            String lang) {
        Sort resolvedSort = resolveSort(pageable);
        SubmissionQueryContext context = buildSubmissionQueryContext(reqDto, resolvedSort);

        List<SubmissionMonitoringQueryPort.SubmissionRow> rows = submissionMonitoringQueryPort.findSubmissionList(
                context.searchQuery(),
                context.year(),
                context.month(),
                resolvedSort,
                lang);

        List<SubmissionMonitoringSubmissionPageResponse.Item> items =
                toItems(rows, lang, context.year(), context.month());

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
                context.normalizedKeyword(),
                context.mailReminderAvailable());

        submissionMonitoringExcelDownloadSystemLogUseCase.save(context.businessId());

        return SubmissionMonitoringSubmissionExcelResponse.of(
                context.now().toOffsetDateTime(),
                scope,
                (long) items.size(),
                items);
    }

    @Override
    public List<SubmissionMonitoringSubmissionPageResponse.Item> getSubmissionsInternal(Long businessId, String lang) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }
        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int year = now.getYear();
        int month = now.getMonthValue();

        Sort sort = Sort.by(Sort.Direction.ASC, "trackingId");
        SubmissionMonitoringQueryPort.SubmissionSearchQuery searchQuery =
                new SubmissionMonitoringQueryPort.SubmissionSearchQuery(
                        businessId, null, null, null, null, null, null, null, List.of());

        List<SubmissionMonitoringQueryPort.SubmissionRow> rows =
                submissionMonitoringQueryPort.findSubmissionList(searchQuery, year, month, sort, lang);

        return toItems(rows, lang, year, month);
    }

    @Override
    public SubmissionMonitoringTotalStatusResponse getTotalSubmissionStatus(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int year = now.getYear();
        int month = now.getMonthValue();

        SubmissionMonitoringQueryPort.TotalSubmissionStatusRow totalRow =
                submissionMonitoringQueryPort.findTotalSubmissionStatus(businessId, year, month);

        return SubmissionMonitoringTotalStatusResponse.of(
                totalRow.getRequiredCount(),
                totalRow.getSubmittedCount(),
                totalRow.getRate());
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
        SubmissionEffectiveDeadlineResult deadline = submissionEffectiveDeadlineQueryUseCase.getEffectiveDeadline(businessId);
        String normalizedKeyword = normalizeKeyword(reqDto.getKeyword());
        List<Long> keywordOwnerIds = normalizedKeyword != null
                ? userQueryPort.findIdsByNameContaining(normalizedKeyword)
                : List.of();

        SubmissionMonitoringQueryPort.SubmissionSearchQuery searchQuery = new SubmissionMonitoringQueryPort.SubmissionSearchQuery(
                businessId,
                reqDto.getSubmissionStatus(),
                reqDto.getModuleId(),
                reqDto.getWorkstreamId(),
                reqDto.getProjectId(),
                reqDto.getInitiativeId(),
                reqDto.getMeasureId(),
                normalizedKeyword,
                keywordOwnerIds);

        return new SubmissionQueryContext(
                businessId,
                now,
                year,
                month,
                deadline.mailReminderAvailable(),
                normalizedKeyword,
                searchQuery);
    }

    private List<SubmissionMonitoringSubmissionPageResponse.Item> toItems(
            List<SubmissionMonitoringQueryPort.SubmissionRow> rows,
            String lang,
            int year,
            int month) {
        Map<String, String> positionNameByCode = comCodeQueryUseCase.getPositions(lang).stream()
                .collect(Collectors.toMap(
                        com.lge.winx.common.api.dto.ComCodeResponse::getCode,
                        com.lge.winx.common.api.dto.ComCodeResponse::getName,
                        (a, b) -> a));
        Map<Long, OwnerInfo> ownerInfoMap = rows.stream()
                .map(SubmissionMonitoringQueryPort.SubmissionRow::getMeasureOwnerId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.collectingAndThen(
                        Collectors.toList(),
                        ownerIds -> userExistenceUseCase.findAllById(ownerIds).stream()
                                .collect(Collectors.toMap(
                                        User::getId,
                                        user -> new OwnerInfo(
                                                user.getName(),
                                                user.getPositionCode() == null ? null : positionNameByCode.get(user.getPositionCode())),
                                        (a, b) -> a))));
        return rows.stream()
                .map(row -> toItem(row, ownerInfoMap, lang, year, month))
                .toList();
    }

    private SubmissionMonitoringSubmissionPageResponse.Item toItem(
            SubmissionMonitoringQueryPort.SubmissionRow row,
            Map<Long, OwnerInfo> ownerInfoMap,
            String lang,
            int year,
            int month) {
        SubmissionStatus status = resolveStatus(row.isSubmitted());
        LocalDateTime lastUpdateDate = maxDateTime(row.getTaskLastUpdateDate(), row.getPotentialLastUpdateDate());

        SubmissionMonitoringSubmissionPageResponse.Status statusDto = new SubmissionMonitoringSubmissionPageResponse.Status();
        statusDto.setCode(status.name());
        statusDto.setLabel(status.getLabel(lang));

        SubmissionMonitoringSubmissionPageResponse.Submission submission =
                new SubmissionMonitoringSubmissionPageResponse.Submission();
        submission.setStatus(statusDto);
        submission.setSubmissionDate(row.getSubmissionDate());

        SubmissionMonitoringSubmissionPageResponse.UpdateStatus updateStatus =
                new SubmissionMonitoringSubmissionPageResponse.UpdateStatus();
        // lastUpdateDate는 전체 최신 이력을 유지하고, Y/N은 기준월 포함 여부로 판단한다.
        updateStatus.setTaskUpdatedYn(resolveUpdatedThisMonthYn(row.getTaskLastUpdateDate(), year, month));
        updateStatus.setPotentialUpdatedYn(resolveUpdatedThisMonthYn(row.getPotentialLastUpdateDate(), year, month));
        updateStatus.setLastUpdateDate(lastUpdateDate);
        updateStatus.setComment(row.getComment());

        SubmissionMonitoringSubmissionPageResponse.Item item = new SubmissionMonitoringSubmissionPageResponse.Item();
        item.setNodeMeasureId(row.getNodeMeasureId());
        item.setTrackingId(row.getTrackingId());
        item.setModuleName(row.getModuleName());
        item.setWorkstreamName(row.getWorkstreamName());
        item.setMeasureName(row.getMeasureName());
        item.setDepartmentName(row.getDepartmentName());
        OwnerInfo ownerInfo = row.getMeasureOwnerId() != null ? ownerInfoMap.get(row.getMeasureOwnerId()) : null;
        item.setMeasureOwnerName(ownerInfo != null ? ownerInfo.name() : null);
        item.setMeasureOwnerPositionName(ownerInfo != null ? ownerInfo.positionName() : null);
        item.setCurrentIl(toGateLevel(row.getCurrentIlCode()));
        item.setIlApprovedDate(row.getIlApprovedDateTime());
        item.setSubmission(submission);
        item.setUpdateStatus(updateStatus);
        item.setApprovalInProgress(row.isApprovalInProgress());
        item.setIsSecure(row.getIsSecure());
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

    private SubmissionStatus resolveStatus(boolean submitted) {
        return submitted ? SubmissionStatus.SUBMITTED : SubmissionStatus.NOT_SUBMITTED;
    }

    private String resolveUpdatedThisMonthYn(LocalDateTime lastUpdateDate, int year, int month) {
        if (lastUpdateDate == null) {
            return "N";
        }
        return lastUpdateDate.getYear() == year && lastUpdateDate.getMonthValue() == month ? "Y" : "N";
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
            boolean mailReminderAvailable,
            String normalizedKeyword,
            SubmissionMonitoringQueryPort.SubmissionSearchQuery searchQuery) {
    }

    private record OwnerInfo(
            String name,
            String positionName) {
    }
}
