package com.lge.winx.biz.measure.coststructure.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Cost Structure account1(대분류) 그룹 행 (소계 포함, account2 하위 그룹 포함)")
public class CostStructureAccount1RowResponse {

    @Schema(description = "account1 코드 (대분류)", example = "AC01")
    private String account1Code;

    @Schema(description = "account1 명칭 (대분류)", example = "인건비")
    private String account1Name;

    @Schema(description = "account2 코드 (대분류)", example = "AC01")
    private String account2Code;

    @Schema(description = "account2 명칭 (대분류)", example = "인건비")
    private String account2Name;

    // ── PLAN / ACTFC 단일 소계 ───────────────────────────────────────────
    @Schema(description = "account1 소계 - 연도 합계")
    private BigDecimal totalAmount;

    @Schema(description = "1월") private BigDecimal amountJan;
    @Schema(description = "2월") private BigDecimal amountFeb;
    @Schema(description = "3월") private BigDecimal amountMar;
    @Schema(description = "4월") private BigDecimal amountApr;
    @Schema(description = "5월") private BigDecimal amountMay;
    @Schema(description = "6월") private BigDecimal amountJun;
    @Schema(description = "7월") private BigDecimal amountJul;
    @Schema(description = "8월") private BigDecimal amountAug;
    @Schema(description = "9월") private BigDecimal amountSep;
    @Schema(description = "10월") private BigDecimal amountOct;
    @Schema(description = "11월") private BigDecimal amountNov;
    @Schema(description = "12월") private BigDecimal amountDec;

    // ── BOTH (Plan + ActFc 동시 출력) ────────────────────────────────────
    @Schema(description = "연도 합계 (Plan)") private BigDecimal totalAmountPlan;
    @Schema(description = "1월 (Plan)") private BigDecimal amountJanPlan;
    @Schema(description = "2월 (Plan)") private BigDecimal amountFebPlan;
    @Schema(description = "3월 (Plan)") private BigDecimal amountMarPlan;
    @Schema(description = "4월 (Plan)") private BigDecimal amountAprPlan;
    @Schema(description = "5월 (Plan)") private BigDecimal amountMayPlan;
    @Schema(description = "6월 (Plan)") private BigDecimal amountJunPlan;
    @Schema(description = "7월 (Plan)") private BigDecimal amountJulPlan;
    @Schema(description = "8월 (Plan)") private BigDecimal amountAugPlan;
    @Schema(description = "9월 (Plan)") private BigDecimal amountSepPlan;
    @Schema(description = "10월 (Plan)") private BigDecimal amountOctPlan;
    @Schema(description = "11월 (Plan)") private BigDecimal amountNovPlan;
    @Schema(description = "12월 (Plan)") private BigDecimal amountDecPlan;

    @Schema(description = "연도 합계 (ActFc)") private BigDecimal totalAmountActfc;
    @Schema(description = "1월 (ActFc)") private BigDecimal amountJanActfc;
    @Schema(description = "2월 (ActFc)") private BigDecimal amountFebActfc;
    @Schema(description = "3월 (ActFc)") private BigDecimal amountMarActfc;
    @Schema(description = "4월 (ActFc)") private BigDecimal amountAprActfc;
    @Schema(description = "5월 (ActFc)") private BigDecimal amountMayActfc;
    @Schema(description = "6월 (ActFc)") private BigDecimal amountJunActfc;
    @Schema(description = "7월 (ActFc)") private BigDecimal amountJulActfc;
    @Schema(description = "8월 (ActFc)") private BigDecimal amountAugActfc;
    @Schema(description = "9월 (ActFc)") private BigDecimal amountSepActfc;
    @Schema(description = "10월 (ActFc)") private BigDecimal amountOctActfc;
    @Schema(description = "11월 (ActFc)") private BigDecimal amountNovActfc;
    @Schema(description = "12월 (ActFc)") private BigDecimal amountDecActfc;

}
