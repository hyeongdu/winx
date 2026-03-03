package com.lge.winx.biz.measure.coststructure.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Cost Structure Measure 개별 데이터 행")
public class CostStructureItemResponse {

    @Schema(description = "순번", example = "1")
    private Integer no;

    @Schema(description = "Measure ID (trackingId)", example = "M-0001")
    private String measureId;

    @Schema(description = "통화 코드", example = "KRW")
    private String currency;

    @Schema(description = "단위", example = "백만원")
    private String unit;

    @Schema(description = "연도 합계")
    private BigDecimal totalAmount;

    // ── 월별 (MONTHLY) ──────────────────────────────────────────────────
    @Schema(description = "1월")
    private BigDecimal amountJan;
    @Schema(description = "2월")
    private BigDecimal amountFeb;
    @Schema(description = "3월")
    private BigDecimal amountMar;
    @Schema(description = "4월")
    private BigDecimal amountApr;
    @Schema(description = "5월")
    private BigDecimal amountMay;
    @Schema(description = "6월")
    private BigDecimal amountJun;
    @Schema(description = "7월")
    private BigDecimal amountJul;
    @Schema(description = "8월")
    private BigDecimal amountAug;
    @Schema(description = "9월")
    private BigDecimal amountSep;
    @Schema(description = "10월")
    private BigDecimal amountOct;
    @Schema(description = "11월")
    private BigDecimal amountNov;
    @Schema(description = "12월")
    private BigDecimal amountDec;

    // ── 분기별 (QUARTERLY) ───────────────────────────────────────────────
    @Schema(description = "1분기 (Jan+Feb+Mar)")
    private BigDecimal amountQ1;
    @Schema(description = "2분기 (Apr+May+Jun)")
    private BigDecimal amountQ2;
    @Schema(description = "3분기 (Jul+Aug+Sep)")
    private BigDecimal amountQ3;
    @Schema(description = "4분기 (Oct+Nov+Dec)")
    private BigDecimal amountQ4;
}
