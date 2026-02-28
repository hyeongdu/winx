package com.lge.winx.fx.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "통화 정보 응답")
public class CurrencyResponse {

    @Schema(description = "통화 코드", example = "KRW")
    private String code;

    @Schema(description = "통화 명 (언어별)", example = "원화")
    private String name;

    @Schema(description = "설명", example = "대한민국 원")
    private String description;

    @Schema(description = "정렬 순서", example = "1")
    private Integer sortOrder;

    @Schema(description = "기본 환율 (데이터 미존재 시 Fallback용)", example = "1300.5000")
    private BigDecimal defaultExchangeRate;
}
