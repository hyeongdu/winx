package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "실행 Potential 저장 항목 요청 (단일 목록 아이템)")
@ToString
public class SavePotentialExecutionItemRequest {

    @Schema(description = "Measure Potential ID (신규 생성 시 null)")
    private Long id;

    @Schema(description = "Measure Potential Detail ID (신규 생성 시 null)")
    private Long detailId;

    @Schema(description = "계정 코드 (신규 생성 시 필수)")
    private String measureAccountCode;

    @Schema(description = "계정 명 (신규 생성 시 필수)")
    private String measureAccountName;

    @Schema(description = "기준 연도", required = true)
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
}
