package com.lge.winx.biz.moduletarget.api.dto;

import com.lge.winx.fx.domain.enums.CurrencyCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

@Schema(description = "Target Upload 생성 요청")
public record TargetUploadCreateRequest(
        @NotNull
        @Positive
        @Schema(description = "Business ID", example = "1")
        Long businessId,

        @NotNull
        @Positive
        @Schema(description = "Module ID", example = "12")
        Long moduleId,

        @NotNull
        @Positive
        @Schema(description = "Year", example = "2026")
        Integer year,

        @NotNull
        @Schema(description = "통화 코드", example = "KRW")
        CurrencyCode currency,

        @NotNull
        @Digits(integer = 15, fraction = 2)
        @Schema(description = "연간 Target 합계 (음수 허용)", example = "770.00")
        BigDecimal annualTarget,

        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "1월(음수 허용)", example = "55.00")
        BigDecimal jan,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "2월(음수 허용)", example = "55.00")
        BigDecimal feb,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "3월(음수 허용)", example = "55.00")
        BigDecimal mar,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "4월(음수 허용)", example = "65.00")
        BigDecimal apr,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "5월(음수 허용)", example = "65.00")
        BigDecimal may,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "6월(음수 허용)", example = "75.00")
        BigDecimal jun,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "7월(음수 허용)", example = "55.00")
        BigDecimal jul,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "8월(음수 허용)", example = "55.00")
        BigDecimal aug,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "9월(음수 허용)", example = "65.00")
        BigDecimal sep,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "10월(음수 허용)", example = "75.00")
        BigDecimal oct,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "11월(음수 허용)", example = "85.00")
        BigDecimal nov,
        @NotNull @Digits(integer = 15, fraction = 2)
        @Schema(description = "12월(음수 허용)", example = "65.00")
        BigDecimal dec
) {
}
