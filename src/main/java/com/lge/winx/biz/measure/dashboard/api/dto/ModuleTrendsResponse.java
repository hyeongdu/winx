package com.lge.winx.biz.measure.dashboard.api.dto;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ModuleTrendsResponse {

    private OffsetDateTime asOf;
    private DashboardScopeMeta scope;
    private List<String> months = new ArrayList<>();
    private List<ModuleTrendItem> items = new ArrayList<>();

    @Getter
    @Setter
    public static class ModuleTrendItem {
        private Long moduleId;
        private String moduleName;
        private java.math.BigDecimal target = java.math.BigDecimal.ZERO;
        private List<TrendPoint> trend = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class TrendPoint {
        private String yearMonth;
        private java.math.BigDecimal potential = java.math.BigDecimal.ZERO;
    }
}
