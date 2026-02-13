package com.lge.winx.biz.measure.dashboard.api.dto;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DashboardMeasuresResponse {

    private OffsetDateTime asOf;
    private DashboardScopeMeta scope;
    private TotalPotentialActFc totalPotentialActFc;
    private TotalMeasures totalMeasures;
    private LevelDonut levelDonut;
    private ModuleDonut moduleDonut;
    private MyMeasures myMeasures;

    @Getter
    @Setter
    public static class TotalPotentialActFc {
        private java.math.BigDecimal totalPotential = java.math.BigDecimal.ZERO;
        private java.math.BigDecimal targetTotal = java.math.BigDecimal.ZERO;
        private java.math.BigDecimal deltaToTarget = java.math.BigDecimal.ZERO;
        private String deltaDirection = "FLAT";
    }

    @Getter
    @Setter
    public static class TotalMeasures {
        private long total;
        private long momDelta;
    }

    @Getter
    @Setter
    public static class LevelDonut {
        private long total;
        private List<LevelItem> items = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class LevelItem {
        private String levelCode;
        private long count;
        private long momDelta;
    }

    @Getter
    @Setter
    public static class ModuleDonut {
        private long total;
        private List<ModuleItem> items = new ArrayList<>();
    }

    @Getter
    @Setter
    public static class ModuleItem {
        private Long moduleId;
        private String moduleName;
        private long count;
        private long momDelta;
    }

    @Getter
    @Setter
    public static class MyMeasures {
        private Long ownerUserId;
        private long myMeasureCount;
        private java.math.BigDecimal myAnnualPotential = java.math.BigDecimal.ZERO;
    }
}
