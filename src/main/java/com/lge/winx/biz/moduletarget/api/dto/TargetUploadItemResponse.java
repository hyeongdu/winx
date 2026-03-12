package com.lge.winx.biz.moduletarget.api.dto;

import com.lge.winx.biz.moduletarget.persistence.port.ModuleTargetQueryPort.ModuleTargetRow;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Target Upload 조회 항목")
public class TargetUploadItemResponse {

    @Schema(description = "module_target ID", example = "101")
    private final Long moduleTargetId;

    @Schema(description = "Module ID", example = "12")
    private final Long moduleId;

    @Schema(description = "Module 이름", example = "Module A")
    private final String moduleName;

    @Schema(description = "연도", example = "2026")
    private final Integer year;

    @Schema(description = "통화 코드", example = "KRW")
    private final String currency;

    @Schema(description = "연간 Target 합계", example = "770.00")
    private final BigDecimal annualTarget;

    @Schema(description = "1월", example = "55.00")
    private final BigDecimal jan;

    @Schema(description = "2월", example = "55.00")
    private final BigDecimal feb;

    @Schema(description = "3월", example = "55.00")
    private final BigDecimal mar;

    @Schema(description = "4월", example = "65.00")
    private final BigDecimal apr;

    @Schema(description = "5월", example = "65.00")
    private final BigDecimal may;

    @Schema(description = "6월", example = "75.00")
    private final BigDecimal jun;

    @Schema(description = "7월", example = "55.00")
    private final BigDecimal jul;

    @Schema(description = "8월", example = "55.00")
    private final BigDecimal aug;

    @Schema(description = "9월", example = "65.00")
    private final BigDecimal sep;

    @Schema(description = "10월", example = "75.00")
    private final BigDecimal oct;

    @Schema(description = "11월", example = "85.00")
    private final BigDecimal nov;

    @Schema(description = "12월", example = "65.00")
    private final BigDecimal dec;

    public static TargetUploadItemResponse from(ModuleTargetRow row) {
        return TargetUploadItemResponse.builder()
                .moduleTargetId(row.getModuleTargetId())
                .moduleId(row.getModuleId())
                .moduleName(row.getModuleName())
                .year(row.getYear())
                .currency(row.getCurrencyCode())
                .annualTarget(row.getTotalAmount())
                .jan(row.getAmountJan())
                .feb(row.getAmountFeb())
                .mar(row.getAmountMar())
                .apr(row.getAmountApr())
                .may(row.getAmountMay())
                .jun(row.getAmountJun())
                .jul(row.getAmountJul())
                .aug(row.getAmountAug())
                .sep(row.getAmountSep())
                .oct(row.getAmountOct())
                .nov(row.getAmountNov())
                .dec(row.getAmountDec())
                .build();
    }
}
