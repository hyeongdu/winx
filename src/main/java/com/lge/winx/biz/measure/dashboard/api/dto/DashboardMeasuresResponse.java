package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "공통 대시보드 Measure 집계 응답")
public class DashboardMeasuresResponse {

    @Schema(description = "응답 시각")
    private OffsetDateTime asOf;

    @Schema(description = "집계 스코프 메타 정보")
    private DashboardScopeMeta scope;

    @Schema(description = "Total Potential Act/FC 위젯")
    private TotalPotentialActFc totalPotentialActFc;

    @Schema(description = "Total Measures 위젯")
    private TotalMeasures totalMeasures;

    @Schema(description = "레벨별 Measure 도넛 위젯")
    private LevelDonut levelDonut;

    @Schema(description = "모듈별 Measure 도넛 위젯")
    private ModuleDonut moduleDonut;

    @Schema(description = "My Measures 위젯")
    private MyMeasures myMeasures;

    @Schema(description = "My Approvals 위젯")
    private MyApprovals myApprovals;

    @Schema(description = "Monthly Update Submission 위젯")
    private MonthlyUpdateSubmission monthlyUpdateSubmission;

    @Getter
    @Setter
    @Schema(description = "Total Potential Act/FC 데이터")
    public static class TotalPotentialActFc {
        @Schema(description = "올해 Potential 합계")
        private java.math.BigDecimal totalPotential = java.math.BigDecimal.ZERO;
        @Schema(description = "현행화 기준 AC 금액 합계")
        private java.math.BigDecimal actualPotential = java.math.BigDecimal.ZERO;
        @Schema(description = "현행화 기준 FC 금액 합계")
        private java.math.BigDecimal forecastPotential = java.math.BigDecimal.ZERO;
        @Schema(description = "올해 Module Target 합계")
        private java.math.BigDecimal targetTotal = java.math.BigDecimal.ZERO;
        @Schema(description = "Target 대비 차이")
        private java.math.BigDecimal deltaToTarget = java.math.BigDecimal.ZERO;
        @Schema(description = "차이 방향 (UP, DOWN, FLAT)")
        private String deltaDirection = "FLAT";
    }

    @Getter
    @Setter
    @Schema(description = "Total Measures 데이터")
    public static class TotalMeasures {
        @Schema(description = "현재 스냅샷 Measure 수")
        private long total;
        @Schema(description = "전월 대비 증감")
        private long momDelta;
    }

    @Getter
    @Setter
    @Schema(description = "레벨별 Measure 도넛 데이터")
    public static class LevelDonut {
        @Schema(description = "전체 Measure 수")
        private long total;
        @Schema(description = "레벨별 항목")
        private List<LevelItem> items = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "레벨별 도넛 항목")
    public static class LevelItem {
        @Schema(description = "Measure 레벨 코드")
        private String levelCode;
        @Schema(description = "레벨별 현재 수량")
        private long count;
        @Schema(description = "레벨별 전월 대비 증감")
        private long momDelta;
    }

    @Getter
    @Setter
    @Schema(description = "모듈별 Measure 도넛 데이터")
    public static class ModuleDonut {
        @Schema(description = "전체 Measure 수")
        private long total;
        @Schema(description = "모듈별 항목")
        private List<ModuleItem> items = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "모듈별 도넛 항목")
    public static class ModuleItem {
        @Schema(description = "모듈 ID")
        private Long moduleId;
        @Schema(description = "모듈명")
        private String moduleName;
        @Schema(description = "모듈별 현재 수량")
        private long count;
        @Schema(description = "모듈별 전월 대비 증감")
        private long momDelta;
    }

    @Getter
    @Setter
    @Schema(description = "내 Measure 데이터")
    public static class MyMeasures {
        @Schema(description = "현재 사용자 ID")
        private Long ownerUserId;
        @Schema(description = "내 Measure 개수")
        private long myMeasureCount;
        @Schema(description = "내 연간 Potential 합계")
        private java.math.BigDecimal myAnnualPotential = java.math.BigDecimal.ZERO;
    }

    @Getter
    @Setter
    @Schema(description = "내 승인 건수 데이터")
    public static class MyApprovals {
        @Schema(description = "내 승인 대상 건수")
        private long myApprovalCount;
    }

    @Getter
    @Setter
    @Schema(description = "월간 업데이트 제출 현황 데이터")
    public static class MonthlyUpdateSubmission {
        @Schema(description = "이번달 제출된 Measure 수")
        private long submittedCount;
        @Schema(description = "이번달 제출 대상 Measure 총수")
        private long totalCount;
        @Schema(description = "제출률(%)")
        private int submissionRate;
    }
}
