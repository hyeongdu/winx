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
@Schema(description = "High Risk Measures - Shortfall 응답")
public class HighRiskShortfallResponse {

    @Schema(description = "서버 기준 시각")
    private OffsetDateTime asOf;

    @Schema(description = "조회 범위 정보")
    private Scope scope;

    @Schema(description = "Plan 대비 부족 과제 목록")
    private List<Item> items = new ArrayList<>();

    @Getter
    @Setter
    public static class Scope {
        private Long businessId;
        private Integer year;
        private String currency;
        private Integer size;
    }

    @Getter
    @Setter
    public static class Item {
        private Long nodeMeasureId;
        private String trackingId;
        private String moduleName;
        private String measureName;
        private Long ownerId;
        private String ownerName;
        private String ownerPositionName;
        private BigDecimal annualPlan;
        private BigDecimal annualPotential;
        private BigDecimal annualDiff;
        @Schema(description = "Measure 보안 여부 (node_measure.is_secure)")
        private Boolean isSecure;
    }
}
