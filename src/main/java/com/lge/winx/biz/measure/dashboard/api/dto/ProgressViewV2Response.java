package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "Progress View V2 대시보드 응답")
public class ProgressViewV2Response {

    @Schema(description = "응답 시각")
    private OffsetDateTime asOf;

    @Schema(description = "집계 적용 스코프")
    private Scope scope;

    @Schema(description = "사업부 전체/필터 적용 합계")
    private Totals totals;

    @Schema(description = "현재 월(1~12)")
    private int currentMonth;

    @Schema(description = "현재 적용된 dimension 타입 (module/workstream/project/initiative/measure)")
    private String activeDimension;

    @Schema(description = "dimension별 Potential 도넛/표 데이터")
    private DonutByDimension donutByDimension;

    @Schema(description = "레벨별 Potential 도넛/표 데이터")
    private DonutByLevel donutByLevel;

    @Schema(description = "dimension별 연간 Forecast 월 스택 데이터")
    private StackedMonthlyByDimension stackedMonthlyByDimension;

    @Schema(description = "레벨별 연간 Forecast 월 스택 데이터")
    private StackedMonthlyByLevel stackedMonthlyByLevel;

    @Getter @Setter
    public static class Scope {
        private Long businessId;
        private Integer year;
        private Integer currentMonth;
        private FilterInputs filterInputs;
        private EffectiveFilter effectiveFilter;
    }

    @Getter @Setter
    public static class FilterInputs {
        private Long moduleId;
        private Long workstreamId;
        private Long projectId;
        private Long initiativeId;
    }

    @Getter @Setter
    public static class EffectiveFilter {
        private String type;
        private Long id;
    }

    @Getter @Setter
    public static class Totals {
        private long businessTotalMeasureCount;
        private BigDecimal businessTotalPotential = BigDecimal.ZERO;
        private long filteredTotalMeasureCount;
        private BigDecimal filteredTotalPotential = BigDecimal.ZERO;
    }

    @Getter @Setter
    public static class BusinessTotals {
        private long measureCount;
        private BigDecimal potentialTotal = BigDecimal.ZERO;
    }

    @Getter @Setter
    public static class DonutByDimension {
        private BusinessTotals businessTotals;
        private List<DimensionItem> items = new ArrayList<>();
    }

    @Getter @Setter
    public static class DimensionItem {
        @Schema(description = "dimension PK")
        private Long id;
        @Schema(description = "dimension 이름")
        private String name;
        @Schema(description = "dimension 타입 (module/workstream/project/initiative/measure). "
                + "workstream 필터 시 project와 직속 initiative가 혼합될 수 있음")
        private String type; // ✅ 추가
        private long measureCount;
        private BigDecimal potentialTotal = BigDecimal.ZERO;
        private BigDecimal countRatio = BigDecimal.ZERO;
        private BigDecimal amountRatio = BigDecimal.ZERO;
    }

    @Getter @Setter
    public static class DonutByLevel {
        private BusinessTotals businessTotals;
        private List<LevelItem> items = new ArrayList<>();
    }

    @Getter @Setter
    public static class LevelItem {
        private String levelCode;
        private String levelName;
        private long measureCount;
        private BigDecimal potentialTotal = BigDecimal.ZERO;
        private BigDecimal countRatio = BigDecimal.ZERO;
        private BigDecimal amountRatio = BigDecimal.ZERO;
    }

    @Getter @Setter
    public static class StackedMonthlyByDimension {
        private List<Integer> months = new ArrayList<>();
        private Integer currentMonth;
        private List<DimensionSeries> series = new ArrayList<>();
    }

    @Getter @Setter
    public static class DimensionSeries {
        @Schema(description = "dimension PK")
        private Long id;
        @Schema(description = "dimension 이름")
        private String name;
        @Schema(description = "dimension 타입 (module/workstream/project/initiative/measure)")
        private String type; // ✅ 추가
        private List<BigDecimal> values = new ArrayList<>();
    }

    @Getter @Setter
    public static class StackedMonthlyByLevel {
        private List<Integer> months = new ArrayList<>();
        private Integer currentMonth;
        private List<LevelSeries> series = new ArrayList<>();
    }

    @Getter @Setter
    public static class LevelSeries {
        private String levelCode;
        private String levelName;
        private List<BigDecimal> values = new ArrayList<>();
    }
}