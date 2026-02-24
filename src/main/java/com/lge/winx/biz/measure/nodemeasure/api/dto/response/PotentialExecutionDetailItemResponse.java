package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Potential 실행 상세 1건 응답 (연도·월별 금액)")
public class PotentialExecutionDetailItemResponse {

    @Schema(description = "Measure Potential Detail ID")
    private Long id;

    @Schema(description = "연도")
    private Integer year;

    @Schema(description = "1월 금액")
    private BigDecimal amountJan;
    @Schema(description = "2월 금액")
    private BigDecimal amountFeb;
    @Schema(description = "3월 금액")
    private BigDecimal amountMar;
    @Schema(description = "4월 금액")
    private BigDecimal amountApr;
    @Schema(description = "5월 금액")
    private BigDecimal amountMay;
    @Schema(description = "6월 금액")
    private BigDecimal amountJun;
    @Schema(description = "7월 금액")
    private BigDecimal amountJul;
    @Schema(description = "8월 금액")
    private BigDecimal amountAug;
    @Schema(description = "9월 금액")
    private BigDecimal amountSep;
    @Schema(description = "10월 금액")
    private BigDecimal amountOct;
    @Schema(description = "11월 금액")
    private BigDecimal amountNov;
    @Schema(description = "12월 금액")
    private BigDecimal amountDec;

    @Schema(description = "합계")
    private BigDecimal totalAmount;

    @Schema(description = "월별 수정 가능 플래그")
    private boolean isEditableJan;
    private boolean isEditableFeb;
    private boolean isEditableMar;
    private boolean isEditableApr;
    private boolean isEditableMay;
    private boolean isEditableJun;
    private boolean isEditableJul;
    private boolean isEditableAug;
    private boolean isEditableSep;
    private boolean isEditableOct;
    private boolean isEditableNov;
    private boolean isEditableDec;
    private boolean isEditableTotalAmount;
}
