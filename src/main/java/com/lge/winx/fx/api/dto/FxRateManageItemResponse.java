package com.lge.winx.fx.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "FX Rate 관리 1건 (통화쌍별 월별 환율)")
public class FxRateManageItemResponse {

    @Schema(description = "exchange_rate.id (수정 시 사용)")
    private final Long id;

    @Schema(description = "기준 통화 (From)", example = "USD")
    private final String fromCurrencyCode;

    @Schema(description = "대상 통화 (To)", example = "KRW")
    private final String toCurrencyCode;

    @Schema(description = "환율 타입 코드 (com_code.group_code='exchange_type_code')", example = "01")
    private final String exchangeTypeCode;

    @Schema(description = "1월 환율")
    private final BigDecimal jan;
    @Schema(description = "2월 환율")
    private final BigDecimal feb;
    @Schema(description = "3월 환율")
    private final BigDecimal mar;
    @Schema(description = "4월 환율")
    private final BigDecimal apr;
    @Schema(description = "5월 환율")
    private final BigDecimal may;
    @Schema(description = "6월 환율")
    private final BigDecimal jun;
    @Schema(description = "7월 환율")
    private final BigDecimal jul;
    @Schema(description = "8월 환율")
    private final BigDecimal aug;
    @Schema(description = "9월 환율")
    private final BigDecimal sep;
    @Schema(description = "10월 환율")
    private final BigDecimal oct;
    @Schema(description = "11월 환율")
    private final BigDecimal nov;
    @Schema(description = "12월 환율")
    private final BigDecimal dec;
}
