package com.lge.winx.biz.measure.dashboard.application;

import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringModuleSummaryResponse;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionRequest;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionStatus;
import com.lge.winx.biz.measure.dashboard.api.dto.SubmissionMonitoringSubmissionPageResponse;
import com.lge.winx.biz.measure.dashboard.application.port.SubmissionMonitoringQueryUseCase;
import com.lge.winx.biz.measure.dashboard.persistence.port.SubmissionMonitoringQueryPort;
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

    @Override
    @PreAuthorize("@authzService.canAccessBusinessFunction(#businessId, 'DASHBOARD_VIEW')")
    public SubmissionMonitoringModuleSummaryResponse getModuleSummary(Long businessId) {
        if (businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }

        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int year = now.getYear();
        int month = now.getMonthValue();

        // 활성 모듈 전체 조회
        List<SubmissionMonitoringQueryPort.ActiveModuleRow> activeModules =
                submissionMonitoringQueryPort.findActiveModules(businessId);

        // 대상 measure를 모듈별 required count로 집계
        List<SubmissionMonitoringQueryPort.ModuleRequiredCountRow> requiredRows =
                submissionMonitoringQueryPort.findModuleRequiredCounts(businessId);

        // 이번 달 제출된 measure를 모듈별 submitted count로 집계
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
    @PreAuthorize("@authzService.canAccessBusinessFunction(#reqDto.businessId, 'DASHBOARD_VIEW')")
    public SubmissionMonitoringSubmissionPageResponse getSubmissions(
            SubmissionMonitoringSubmissionRequest reqDto,
            Pageable pageable) {
        // businessId는 권한/조회 범위 검증을 위한 필수 값
        if (reqDto == null || reqDto.getBusinessId() == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "businessId is required.");
        }
        Long businessId = reqDto.getBusinessId();

        // 이번 달(year/month) 기준으로 제출/마감 상태 계산
        ZonedDateTime now = AppClock.nowDateTime().atZone(AppClock.getDefaultZoneId());
        int year = now.getYear();
        int month = now.getMonthValue();

        // 정렬 필드 검증 + 기본 정렬(trackingId asc) 보정
        Pageable resolvedPageable = resolvePageable(pageable);
        PageSortUtil.validateSort(resolvedPageable, ALLOWED_SUBMISSION_SORT_FIELDS);

        // 마감 설정으로 마감 경과 여부 판단(해당 연/월 우선, 없으면 반복 설정 fallback)
        SubmissionMonitoringQueryPort.DeadlineSettingRow deadline =
                submissionMonitoringQueryPort.findEffectiveDeadline(businessId, year, month);
        boolean hasDeadline = deadline != null && deadline.getDay() != null && deadline.getTime() != null;
        boolean deadlinePassed = hasDeadline && isDeadlinePassed(year, month, deadline, now.toLocalDateTime());
        String normalizedKeyword = normalizeKeyword(reqDto.getKeyword());

        // API 요청 DTO를 persistence 조회 조건 객체로 변환
        SubmissionMonitoringQueryPort.SubmissionSearchQuery searchQuery = new SubmissionMonitoringQueryPort.SubmissionSearchQuery(
                businessId,
                reqDto.getSubmissionStatus(),
                reqDto.getModuleId(),
                reqDto.getWorkstreamId(),
                reqDto.getProjectId(),
                reqDto.getInitiativeId(),
                reqDto.getMeasureId(),
                normalizedKeyword);

        // 목록/전체건수를 DB에서 조회(페이지네이션 적용)
        SubmissionMonitoringQueryPort.SubmissionPageResult pageResult =
                submissionMonitoringQueryPort.findSubmissionPage(
                        searchQuery, year, month, hasDeadline, deadlinePassed, resolvedPageable);

        // Row -> API 응답 Item 변환(상태/변경여부 계산 포함)
        List<SubmissionMonitoringSubmissionPageResponse.Item> items = pageResult.getRows().stream()
                .map(row -> toItem(row, hasDeadline, deadlinePassed))
                .toList();

                SubmissionMonitoringSubmissionPageResponse.Scope scope = SubmissionMonitoringSubmissionPageResponse.Scope.of(
                businessId,
                year,
                month,
                reqDto.getSubmissionStatus(),
                reqDto.getModuleId(),
                reqDto.getWorkstreamId(),
                reqDto.getProjectId(),
                reqDto.getInitiativeId(),
                reqDto.getMeasureId(),
                normalizedKeyword);

        int pageSize = resolvedPageable.getPageSize();
        long total = pageResult.getTotalCount();
        SubmissionMonitoringSubmissionPageResponse.Page page = SubmissionMonitoringSubmissionPageResponse.Page.of(
                resolvedPageable.getPageNumber(),
                pageSize,
                total,
                pageSize <= 0 ? 0 : (int) Math.ceil((double) total / pageSize));

        return SubmissionMonitoringSubmissionPageResponse.of(
                now.toOffsetDateTime(),
                scope,
                page,
                items);
    }

    private SubmissionMonitoringSubmissionPageResponse.Item toItem(
            SubmissionMonitoringQueryPort.SubmissionRow row,
            boolean hasDeadline,
            boolean deadlinePassed) {
        // 제출여부 + 마감경과를 기반으로 화면 상태코드 계산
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
        // 가장 최근 제출(reg_dtm) 이후 이력 존재 여부를 Y/N으로 계산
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
}
