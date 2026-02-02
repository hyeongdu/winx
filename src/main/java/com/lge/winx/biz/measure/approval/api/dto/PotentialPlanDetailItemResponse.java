package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 01→02 PLAN→IMPLEMENTATION(IL2) 승인 요청 시 Potential Plan 상세 1건 (measure_potential_plan_detail) — 프론트 노출용
 */
@Getter
@Setter
@NoArgsConstructor
@ToString
@Schema(description = "Potential Plan 상세 1건 (연도·월별 금액)")
public class PotentialPlanDetailItemResponse {

    @Schema(description = "Potential Plan Detail ID (재승인 요청 시 기존 ID, 없으면 null)")
    private Long potentialPlanDetailId;

    @Schema(description = "연도", example = "2025")
    private Integer year;

    @Schema(description = "1월 금액")
    private BigDecimal amountJan;
    @Schema(description = "2월 금액")
    private BigDecimal amountFeb;
    @Schema(description = "3월 금액")
    private BigDecimal amountMar;
    @Schema(description = "4월 금액")
    private BigDecimal amountApr;
    @Schema(description = "5월 금액")
    private BigDecimal amountMay;
    @Schema(description = "6월 금액")
    private BigDecimal amountJun;
    @Schema(description = "7월 금액")
    private BigDecimal amountJul;
    @Schema(description = "8월 금액")
    private BigDecimal amountAug;
    @Schema(description = "9월 금액")
    private BigDecimal amountSep;
    @Schema(description = "10월 금액")
    private BigDecimal amountOct;
    @Schema(description = "11월 금액")
    private BigDecimal amountNov;
    @Schema(description = "12월 금액")
    private BigDecimal amountDec;
    @Schema(description = "연도별·월별 금액 합계")
    private BigDecimal totalAmount;
}
