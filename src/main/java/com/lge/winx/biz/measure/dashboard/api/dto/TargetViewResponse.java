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
@Schema(description = "Target View 대시보드 응답")
public class TargetViewResponse {

    @Schema(description = "응답 시각")
    private OffsetDateTime asOf;

    @Schema(description = "적용 스코프")
    private Scope scope;

    @Schema(description = "Potential 트렌드 요약 및 시계열")
    private PotentialTrend potentialTrend;

    @Schema(description = "모듈별 Potential 데이터")
    private PotentialByModule potentialByModule;

    @Schema(description = "Potential 트렌드 테이블 데이터")
    private PotentialTrendTable potentialTrendTable;

    @Getter
    @Setter
    @Schema(description = "응답 스코프 정보")
    public static class Scope {
        @Schema(description = "사업 ID")
        private Long businessId;
        @Schema(description = "조회 연도")
        private Integer year;
        @Schema(description = "조회 통화 코드")
        private String currency;
        @Schema(description = "집계 주기(MONTH|QUARTER)")
        private String periodType;
    }

    @Getter
    @Setter
    @Schema(description = "Potential Trend 영역")
    public static class PotentialTrend {
        @Schema(description = "주기 목록(MONTH:1~12, QUARTER:1~4)")
        private List<Integer> periods = new ArrayList<>();
        @Schema(description = "Target 시계열 값")
        private List<BigDecimal> targetSeries = new ArrayList<>();
        @Schema(description = "Potential 시계열 값")
        private List<BigDecimal> potentialSeries = new ArrayList<>();
        @Schema(description = "연간 Target 합계")
        private BigDecimal annualTarget = BigDecimal.ZERO;
        @Schema(description = "연간 Potential 합계")
        private BigDecimal annualPotential = BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @Schema(description = "Potential by Module 영역")
    public static class PotentialByModule {
        @Schema(description = "주기 목록(MONTH:1~12, QUARTER:1~4)")
        private List<Integer> periods = new ArrayList<>();
        @Schema(description = "모듈별 데이터 목록")
        private List<ModuleItem> items = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "모듈별 항목")
    public static class ModuleItem {
        @Schema(description = "모듈 ID")
        private Long moduleId;
        @Schema(description = "모듈명")
        private String moduleName;
        @Schema(description = "주기별 Target 값")
        private List<BigDecimal> periodTargetValues = new ArrayList<>();
        @Schema(description = "주기별 Potential 값")
        private List<BigDecimal> periodPotentialValues = new ArrayList<>();
        @Schema(description = "연간 Target 합계")
        private BigDecimal annualTarget = BigDecimal.ZERO;
        @Schema(description = "연간 Potential 합계")
        private BigDecimal annualPotential = BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @Schema(description = "Potential Trend Table 영역")
    public static class PotentialTrendTable {
        @Schema(description = "주기 목록(MONTH:1~12, QUARTER:1~4)")
        private List<Integer> periods = new ArrayList<>();
        @Schema(description = "전체 행")
        private TableRow totalRow;
        @Schema(description = "모듈별 행 목록")
        private List<TableRow> moduleRows = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "테이블 행 데이터")
    public static class TableRow {
        @Schema(description = "모듈 ID(전체 행은 null)")
        private Long moduleId;
        @Schema(description = "모듈명(전체 행은 Total)")
        private String moduleName;
        @Schema(description = "주기별 Target 값")
        private List<BigDecimal> targetValues = new ArrayList<>();
        @Schema(description = "주기별 Potential 값")
        private List<BigDecimal> potentialValues = new ArrayList<>();
        @Schema(description = "주기별 차이값(potential - target)")
        private List<BigDecimal> diffValues = new ArrayList<>();
        @Schema(description = "연간 Target 합계")
        private BigDecimal annualTarget = BigDecimal.ZERO;
        @Schema(description = "연간 Potential 합계")
        private BigDecimal annualPotential = BigDecimal.ZERO;
        @Schema(description = "연간 차이값(annualPotential - annualTarget)")
        private BigDecimal annualDiff = BigDecimal.ZERO;
    }
}
