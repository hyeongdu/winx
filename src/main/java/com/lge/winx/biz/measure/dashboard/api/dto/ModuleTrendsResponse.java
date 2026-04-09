package com.lge.winx.biz.measure.dashboard.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Schema(description = "모듈별 월간 Potential 트렌드 응답")
public class ModuleTrendsResponse {

    @Schema(description = "응답 시각")
    private OffsetDateTime asOf;
    @Schema(description = "집계 스코프 메타 정보")
    private DashboardScopeMeta scope;
    @Schema(description = "요청 기준 월 목록(yyyy-MM)")
    private List<String> months = new ArrayList<>();
    @Schema(description = "모듈별 트렌드 항목")
    private List<ModuleTrendItem> items = new ArrayList<>();

    @Getter
    @Setter
    @Schema(description = "모듈별 트렌드 데이터")
    public static class ModuleTrendItem {
        @Schema(description = "모듈 ID")
        private Long moduleId;
        @Schema(description = "모듈명")
        private String moduleName;
        @Schema(description = "모듈 Target")
        private java.math.BigDecimal target = java.math.BigDecimal.ZERO;
        @Schema(description = "월별 Potential 포인트")
        private List<TrendPoint> trend = new ArrayList<>();
    }

    @Getter
    @Setter
    @Schema(description = "월별 Potential 포인트")
    public static class TrendPoint {
        @Schema(description = "연월(yyyy-MM)")
        private String yearMonth;
        @Schema(description = "Potential 값")
        private java.math.BigDecimal actual = java.math.BigDecimal.ZERO;
        @Schema(description = "FC 합계")
        private java.math.BigDecimal forecast = java.math.BigDecimal.ZERO;
    }
}
