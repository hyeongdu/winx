package com.lge.winx.biz.moduletarget.api.dto;

import com.lge.winx.fx.domain.enums.CurrencyCode;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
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
        @DecimalMin(value = "0.0")
        @Digits(integer = 15, fraction = 2)
        @Schema(description = "연간 Target 합계", example = "770.00")
        BigDecimal annualTarget,

        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "1월", example = "55.00")
        BigDecimal jan,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "2월", example = "55.00")
        BigDecimal feb,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "3월", example = "55.00")
        BigDecimal mar,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "4월", example = "65.00")
        BigDecimal apr,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "5월", example = "65.00")
        BigDecimal may,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "6월", example = "75.00")
        BigDecimal jun,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "7월", example = "55.00")
        BigDecimal jul,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "8월", example = "55.00")
        BigDecimal aug,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "9월", example = "65.00")
        BigDecimal sep,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "10월", example = "75.00")
        BigDecimal oct,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "11월", example = "85.00")
        BigDecimal nov,
        @NotNull @DecimalMin(value = "0.0") @Digits(integer = 15, fraction = 2)
        @Schema(description = "12월", example = "65.00")
        BigDecimal dec
) {
}
