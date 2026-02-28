package com.lge.winx.fx.api.dto;

import com.lge.winx.fx.domain.enums.CurrencyCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "환율 조회 요청 (연도별·월별)")
public class ExchangeRateQueryRequest {

    @Schema(description = "비즈니스 ID (null이면 전체 공용)", example = "1")
    private final Long nodeBusinessId;

    @Schema(description = "시작 연도", example = "2025")
    @NotNull
    private final Integer startYear;

    @Schema(description = "종료 연도", example = "2027")
    @NotNull
    private final Integer endYear;

    @Schema(description = "기준 통화 (From)")
    @NotNull
    private final CurrencyCode fromCurrency;

    @Schema(description = "대상 통화 (To)")
    @NotNull
    private final CurrencyCode toCurrency;

    @Schema(description = "법인/본사 구분 (null이면 HQ)")
    private final String subsidiary;

    @Schema(description = "환율 타입 (null이면 TTM)")
    private final String exchangeType;

    /** Request에서 사용할 subsidiary (null이면 HQ) */
    public String resolveSubsidiary() {
        return subsidiary != null && !subsidiary.isBlank() ? subsidiary : "HQ";
    }

    /** Request에서 사용할 exchangeType (null이면 TTM) */
    public String resolveExchangeType() {
        return exchangeType != null && !exchangeType.isBlank() ? exchangeType : "TTM";
    }
}
