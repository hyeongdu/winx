package com.lge.winx.fx.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "FX Rate 관리 1건 요청 (id 있으면 수정, 없으면 등록). exchangeType은 서버에서 01로 저장.")
public class FxRateManageItemRequest {

    @Schema(description = "exchange_rate.id. null이면 INSERT, 있으면 UPDATE")
    private Long id;

    @NotNull(message = "fromCurrencyCode는 필수입니다.")
    @Schema(description = "기준 통화 (From)", example = "USD", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fromCurrencyCode;

    @NotNull(message = "toCurrencyCode는 필수입니다.")
    @Schema(description = "대상 통화 (To)", example = "KRW", requiredMode = Schema.RequiredMode.REQUIRED)
    private String toCurrencyCode;

    @Schema(description = "1월 환율")
    private BigDecimal jan;
    @Schema(description = "2월 환율")
    private BigDecimal feb;
    @Schema(description = "3월 환율")
    private BigDecimal mar;
    @Schema(description = "4월 환율")
    private BigDecimal apr;
    @Schema(description = "5월 환율")
    private BigDecimal may;
    @Schema(description = "6월 환율")
    private BigDecimal jun;
    @Schema(description = "7월 환율")
    private BigDecimal jul;
    @Schema(description = "8월 환율")
    private BigDecimal aug;
    @Schema(description = "9월 환율")
    private BigDecimal sep;
    @Schema(description = "10월 환율")
    private BigDecimal oct;
    @Schema(description = "11월 환율")
    private BigDecimal nov;
    @Schema(description = "12월 환율")
    private BigDecimal dec;
}
