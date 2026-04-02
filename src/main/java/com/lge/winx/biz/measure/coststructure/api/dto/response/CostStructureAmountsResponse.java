package com.lge.winx.biz.measure.coststructure.api.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "월별 금액 (합계 포함)")
public class CostStructureAmountsResponse {

    @Schema(description = "연도 합계") private BigDecimal totalAmount;
    @Schema(description = "1월")  private BigDecimal amountJan;
    @Schema(description = "2월")  private BigDecimal amountFeb;
    @Schema(description = "3월")  private BigDecimal amountMar;
    @Schema(description = "4월")  private BigDecimal amountApr;
    @Schema(description = "5월")  private BigDecimal amountMay;
    @Schema(description = "6월")  private BigDecimal amountJun;
    @Schema(description = "7월")  private BigDecimal amountJul;
    @Schema(description = "8월")  private BigDecimal amountAug;
    @Schema(description = "9월")  private BigDecimal amountSep;
    @Schema(description = "10월") private BigDecimal amountOct;
    @Schema(description = "11월") private BigDecimal amountNov;
    @Schema(description = "12월") private BigDecimal amountDec;
}
