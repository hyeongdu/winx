package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "구체화 섹션 Financial Effect 정보")
public class SpecificationFinancialEffectResponse {

    @Schema(description = "Potential ID")
    private Long id;

    @Schema(description = "Potential Detail ID")
    private Long detailId;

    @Schema(description = "Measure ID")
    private Long measureId;

    @Schema(description = "Tracking ID")
    private String trackingId;

    @Schema(description = "부모 계정 코드")
    private String parentAccountCode;

    @Schema(description = "부모 계정명")
    private String parentAccountCodeName;

    @Schema(description = "계정 코드")
    private String accountCode;

    @Schema(description = "계정명")
    private String accountCodeName;

    @Schema(description = "계정명")
    private String accountName;

    @Schema(description = "연도")
    private Integer year;

    @Schema(description = "1월 계획")
    private BigDecimal jan;

    @Schema(description = "2월 계획")
    private BigDecimal feb;

    @Schema(description = "3월 계획")
    private BigDecimal mar;

    @Schema(description = "4월 계획")
    private BigDecimal apr;

    @Schema(description = "5월 계획")
    private BigDecimal may;

    @Schema(description = "6월 계획")
    private BigDecimal jun;

    @Schema(description = "7월 계획")
    private BigDecimal jul;

    @Schema(description = "8월 계획")
    private BigDecimal aug;

    @Schema(description = "9월 계획")
    private BigDecimal sep;

    @Schema(description = "10월 계획")
    private BigDecimal oct;

    @Schema(description = "11월 계획")
    private BigDecimal nov;

    @Schema(description = "12월 계획")
    private BigDecimal dec;
}
