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
@Schema(description = "Target View Act/FC 셀 클릭 Measure 목록 응답")
public class TargetViewMeasureListResponse {

    @Schema(description = "응답 시각")
    private OffsetDateTime asOf;

    @Schema(description = "조회 스코프")
    private Scope scope;

    @Schema(description = "슬라이스 정보")
    private SliceInfo slice;

    @Schema(description = "Measure 목록")
    private List<Item> items = new ArrayList<>();

    @Getter
    @Setter
    @Schema(description = "조회 스코프 정보")
    public static class Scope {
        @Schema(description = "사업 ID")
        private Long businessId;
        @Schema(description = "조회 연도")
        private Integer year;
        @Schema(description = "통화 코드")
        private String currency;
        @Schema(description = "집계 주기(MONTH|QUARTER)")
        private String periodType;
        @Schema(description = "조회 주기 번호(MONTH:1~12, QUARTER:1~4)")
        private Integer periodNo;
        @Schema(description = "모듈 ID(없으면 Total 기준)")
        private Long moduleId;
    }

    @Getter
    @Setter
    @Schema(description = "슬라이스 메타")
    public static class SliceInfo {
        @Schema(description = "요청 크기")
        private int size;
        @Schema(description = "다음 조회 존재 여부")
        private boolean hasNext;
        @Schema(description = "다음 조회 커서")
        private String nextCursor;
    }

    @Getter
    @Setter
    @Schema(description = "Measure 항목")
    public static class Item {
        @Schema(description = "목록 번호(1-base)")
        private long no;
        @Schema(description = "node_measure.id")
        private Long nodeMeasureId;
        @Schema(description = "Measure ID(tracking_id)")
        private String trackingId;
        @Schema(description = "Measure 이름")
        private String name;
        @Schema(description = "Measure Owner ID")
        private Long measureOwnerId;
        @Schema(description = "Owner 이름")
        private String measureOwnerName;
        @Schema(description = "상태 코드")
        private String measureStatusCode;
        @Schema(description = "상태 이름")
        private String measureStatusName;
        @Schema(description = "선택 기간 Potential 합계")
        private BigDecimal periodPotential = BigDecimal.ZERO;
        @Schema(description = "보안 Measure 여부 (node_measure.is_secure)")
        private Boolean isSecure;
    }
}
