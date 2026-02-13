package com.lge.winx.biz.measure.dashboard.api.dto;

import java.time.ZonedDateTime;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardScopeMeta {

    private Long businessId;
    private Integer year;
    private String timezone;
    private SnapshotScope snapshot;
    private MomPopulationScope momPopulation;
    private MomWindow momWindow;

    public static DashboardScopeMeta ofCommon(Long businessId, Integer year, ZonedDateTime now) {
        DashboardScopeMeta scope = new DashboardScopeMeta();
        scope.businessId = businessId;
        scope.year = year;
        scope.timezone = "Asia/Seoul";

        SnapshotScope snapshotScope = new SnapshotScope();
        snapshotScope.setStatusExcluded(java.util.List.of("01", "02"));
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
        return scope;
    }

    public static DashboardScopeMeta ofSnapshotOnly(Long businessId, Integer year) {
        DashboardScopeMeta scope = new DashboardScopeMeta();
        scope.businessId = businessId;
        scope.year = year;
        scope.timezone = "Asia/Seoul";

        SnapshotScope snapshotScope = new SnapshotScope();
        snapshotScope.setStatusExcluded(java.util.List.of("01", "02"));
        snapshotScope.setIsActiveOnly(true);
        scope.snapshot = snapshotScope;
        return scope;
    }

    @Getter
    @Setter
    public static class SnapshotScope {
        private java.util.List<String> statusExcluded;
        private Boolean isActiveOnly;
    }

    @Getter
    @Setter
    public static class MomPopulationScope {
        private String statusFilter;
        private String isActiveFilter;
    }

    @Getter
    @Setter
    public static class MomWindow {
        private String type;
        private String month;
    }
}
