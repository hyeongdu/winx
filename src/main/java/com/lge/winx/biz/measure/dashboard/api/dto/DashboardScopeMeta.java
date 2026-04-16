package com.lge.winx.biz.measure.dashboard.api.dto;

import com.lge.winx.common.enums.ComMeasureStatusCode;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.ZonedDateTime;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "대시보드 집계 스코프 메타 정보")
public class DashboardScopeMeta {
    private static final List<String> COMMON_SNAPSHOT_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.DROP.getCode(),
            ComMeasureStatusCode.Ready.getCode());
    private static final List<String> SNAPSHOT_ONLY_EXCLUDED_STATUS = List.of(
            ComMeasureStatusCode.DROP.getCode());

    @Schema(description = "사업 ID")
    private Long businessId;
    @Schema(description = "조회 연도")
    private Integer year;
    @Schema(description = "요청 통화 코드")
    private String currencyCode;
    @Schema(description = "타임존")
    private String timezone;
    @Schema(description = "스냅샷 집계 조건")
    private SnapshotScope snapshot;
    @Schema(description = "MoM 집계 모수 조건")
    private MomPopulationScope momPopulation;
    @Schema(description = "MoM 집계 윈도우")
    private MomWindow momWindow;
    @Schema(description = "Live 데이터 기준 월 정보")
    private LiveDataWindow liveDataWindow;

    public static DashboardScopeMeta ofCommon(
            Long businessId,
            Integer year,
            String currencyCode,
            ZonedDateTime now,
            Integer liveMonth,
            Integer comparisonMonth,
            List<Integer> snapshotMonths) {
        DashboardScopeMeta scope = new DashboardScopeMeta();
        scope.businessId = businessId;
        scope.year = year;
        scope.currencyCode = currencyCode;
        scope.timezone = "Asia/Seoul";

        SnapshotScope snapshotScope = new SnapshotScope();
        snapshotScope.setStatusExcluded(COMMON_SNAPSHOT_EXCLUDED_STATUS);
        snapshotScope.setIsActiveOnly(true);
        scope.snapshot = snapshotScope;

        MomPopulationScope momScope = new MomPopulationScope();
        momScope.setStatusFilter("NONE");
        momScope.setIsActiveFilter("NONE");
        scope.momPopulation = momScope;

        MomWindow window = new MomWindow();
        window.setType("MONTH");
        window.setMonth(String.format("%04d-%02d", now.getYear(), now.getMonthValue()));
        scope.momWindow = window;
        LiveDataWindow liveWindow = new LiveDataWindow();
        liveWindow.setLiveMonth(liveMonth);
        liveWindow.setComparisonMonth(comparisonMonth);
        liveWindow.setSnapshotMonths(snapshotMonths);
        scope.liveDataWindow = liveWindow;
        return scope;
    }

    public static DashboardScopeMeta ofSnapshotOnly(Long businessId, Integer year, String currencyCode) {
        DashboardScopeMeta scope = new DashboardScopeMeta();
        scope.businessId = businessId;
        scope.year = year;
        scope.currencyCode = currencyCode;
        scope.timezone = "Asia/Seoul";

        SnapshotScope snapshotScope = new SnapshotScope();
        snapshotScope.setStatusExcluded(SNAPSHOT_ONLY_EXCLUDED_STATUS);
        snapshotScope.setIsActiveOnly(true);
        scope.snapshot = snapshotScope;
        return scope;
    }

    @Getter
    @Setter
    @Schema(description = "스냅샷 집계 조건")
    public static class SnapshotScope {
        @Schema(description = "제외 상태 코드 목록")
        private java.util.List<String> statusExcluded;
        @Schema(description = "활성 데이터만 포함 여부")
        private Boolean isActiveOnly;
    }

    @Getter
    @Setter
    @Schema(description = "MoM 집계 모수 조건")
    public static class MomPopulationScope {
        @Schema(description = "상태 필터 정책")
        private String statusFilter;
        @Schema(description = "활성 여부 필터 정책")
        private String isActiveFilter;
    }

    @Getter
    @Setter
    @Schema(description = "MoM 집계 윈도우")
    public static class MomWindow {
        @Schema(description = "윈도우 타입")
        private String type;
        @Schema(description = "기준 월(yyyy-MM)")
        private String month;
    }

    @Getter
    @Setter
    @Schema(description = "Live 데이터 기준 월 정보")
    public static class LiveDataWindow {
        @Schema(description = "현행화 집계 기준 월")
        private Integer liveMonth;
        @Schema(description = "MoM 비교 기준 월")
        private Integer comparisonMonth;
        @Schema(description = "연도 내 snapshot 존재 월 목록")
        private List<Integer> snapshotMonths;
    }
}

