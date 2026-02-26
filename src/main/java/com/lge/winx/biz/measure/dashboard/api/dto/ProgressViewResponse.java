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
@Schema(description = "Progress View 대시보드 응답")
public class ProgressViewResponse {

    @Schema(description = "응답 시각")
    private OffsetDateTime asOf;

    @Schema(description = "집계 적용 스코프")
    private Scope scope;

    @Schema(description = "사업부 전체/필터 적용 합계")
    private Totals totals;

    @Schema(description = "현재 월(1~12)")
    private int currentMonth;

    @Schema(description = "모듈별 Potential 도넛/표 데이터")
    private DonutByModule donutByModule;

    @Schema(description = "레벨별 Potential 도넛/표 데이터")
    private DonutByLevel donutByLevel;

    @Schema(description = "모듈별 연간 Forecast 월 스택 데이터")
    private StackedMonthlyByModule stackedMonthlyByModule;

    @Schema(description = "레벨별 연간 Forecast 월 스택 데이터")
    private StackedMonthlyByLevel stackedMonthlyByLevel;

    @Getter
    @Setter
    @Schema(description = "응답 스코프 정보")
    public static class Scope {
        @Schema(description = "사업 ID")
        private Long businessId;
        @Schema(description = "조회 연도")
        private Integer year;
        @Schema(description = "현재 월(1~12)")
        private Integer currentMonth;
        @Schema(description = "입력 필터 원본")
        private FilterInputs filterInputs;
        @Schema(description = "실제 집계에 적용된 필터")
        private EffectiveFilter effectiveFilter;
    }

    @Getter
    @Setter
    @Schema(description = "요청 입력 필터")
    public static class FilterInputs {
        @Schema(description = "모듈 ID(옵션)")
        private Long moduleId;
        @Schema(description = "워크스트림 ID(옵션)")
        private Long workstreamId;
        @Schema(description = "프로젝트 ID(옵션)")
        private Long projectId;
        @Schema(description = "이니셔티브 ID(옵션)")
        private Long initiativeId;
    }

    @Getter
    @Setter
    @Schema(description = "실제 적용 필터")
    public static class EffectiveFilter {
        @Schema(description = "적용 필터 타입(module/workstream/project/initiative/none)")
        private String type;
        @Schema(description = "적용 필터 ID")
        private Long id;
    }

    @Getter
    @Setter
    @Schema(description = "합계 정보")
    public static class Totals {
        @Schema(description = "사업부 전체 Measure 개수")
        private long businessTotalMeasureCount;
        @Schema(description = "사업부 전체 Potential 합계")
        private BigDecimal businessTotalPotential = BigDecimal.ZERO;
        @Schema(description = "필터 적용 Measure 개수")
        private long filteredTotalMeasureCount;
        @Schema(description = "필터 적용 Potential 합계")
        private BigDecimal filteredTotalPotential = BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @Schema(description = "사업부 전체 기준 값")
    public static class BusinessTotals {
        @Schema(description = "Measure 개수")
        private long measureCount;
        @Schema(description = "Potential 합계")
        private BigDecimal potentialTotal = BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @Schema(description = "모듈별 도넛/표 데이터")
    public static class DonutByModule {
        @Schema(description = "사업부 전체 기준 값")
        private BusinessTotals businessTotals;
        @Schema(description = "모듈별 항목 목록")
        private List<ModuleItem> items = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "레벨별 도넛/표 데이터")
    public static class DonutByLevel {
        @Schema(description = "사업부 전체 기준 값")
        private BusinessTotals businessTotals;
        @Schema(description = "레벨별 항목 목록")
        private List<LevelItem> items = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "모듈별 도넛/표 항목")
    public static class ModuleItem {
        @Schema(description = "모듈 ID")
        private Long moduleId;
        @Schema(description = "모듈명")
        private String moduleName;
        @Schema(description = "Measure 개수")
        private long measureCount;
        @Schema(description = "Potential 합계")
        private BigDecimal potentialTotal = BigDecimal.ZERO;
        @Schema(description = "개수 비율(사업부 전체 대비, 0~1)")
        private BigDecimal countRatio = BigDecimal.ZERO;
        @Schema(description = "금액 비율(사업부 전체 대비, 0~1)")
        private BigDecimal amountRatio = BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @Schema(description = "레벨별 도넛/표 항목")
    public static class LevelItem {
        @Schema(description = "레벨 코드")
        private String levelCode;
        @Schema(description = "레벨명")
        private String levelName;
        @Schema(description = "Measure 개수")
        private long measureCount;
        @Schema(description = "Potential 합계")
        private BigDecimal potentialTotal = BigDecimal.ZERO;
        @Schema(description = "개수 비율(사업부 전체 대비, 0~1)")
        private BigDecimal countRatio = BigDecimal.ZERO;
        @Schema(description = "금액 비율(사업부 전체 대비, 0~1)")
        private BigDecimal amountRatio = BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @Schema(description = "모듈별 월 스택 데이터")
    public static class StackedMonthlyByModule {
        @Schema(description = "월 목록(1~12)")
        private List<Integer> months = new ArrayList<>();
        @Schema(description = "현재 월(1~12)")
        private Integer currentMonth;
        @Schema(description = "모듈별 시리즈")
        private List<ModuleSeries> series = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "레벨별 월 스택 데이터")
    public static class StackedMonthlyByLevel {
        @Schema(description = "월 목록(1~12)")
        private List<Integer> months = new ArrayList<>();
        @Schema(description = "현재 월(1~12)")
        private Integer currentMonth;
        @Schema(description = "레벨별 시리즈")
        private List<LevelSeries> series = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "모듈별 월 시리즈")
    public static class ModuleSeries {
        @Schema(description = "모듈 ID")
        private Long moduleId;
        @Schema(description = "모듈명")
        private String moduleName;
        @Schema(description = "월별 값(1월~12월 순서)")
        private List<BigDecimal> values = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "레벨별 월 시리즈")
    public static class LevelSeries {
        @Schema(description = "레벨 코드")
        private String levelCode;
        @Schema(description = "레벨명")
        private String levelName;
        @Schema(description = "월별 값(1월~12월 순서)")
        private List<BigDecimal> values = new ArrayList<>();
    }
}
