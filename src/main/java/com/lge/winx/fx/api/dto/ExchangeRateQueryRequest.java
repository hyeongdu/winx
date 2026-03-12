package com.lge.winx.fx.api.dto;

import com.lge.winx.fx.domain.enums.CurrencyCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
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
@Schema(description = "환율 조회 요청 (연도별·월별)")
public class ExchangeRateQueryRequest {

    @NotNull(message = "nodeBusinessId는 필수값입니다.")
    @Schema(description = "비즈니스 ID", example = "1", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long nodeBusinessId;

    @Schema(description = "시작 연도", example = "2025")
    @NotNull
    private Integer startYear;

    @Schema(description = "종료 연도", example = "2027")
    @NotNull
    private Integer endYear;

    @Schema(description = "기준 통화 (From)")
    @NotNull
    private CurrencyCode fromCurrency;

    @Schema(description = "대상 통화 (To)")
    @NotNull
    private CurrencyCode toCurrency;

    /** 환율 타입 코드 (com_code.group_code='exchange_type_code'). null/blank면 adapter에서 기본값(01) 처리 */
    @Schema(description = "환율 타입 코드 (null이면 디폴트 01)")
    private String exchangeType;
}
