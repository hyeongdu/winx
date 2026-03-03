package com.lge.winx.biz.measure.coststructure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "Cost Structure 조회 행 응답")
public class CostStructureRowResponse {

    @Schema(description = "순번 (데이터 행에만 존재, 소계/합계 행은 null)", example = "1")
    private Integer no;

    @Schema(description = "행 타입 (DATA / SUBTOTAL / TOTAL)", example = "DATA")
    private RowType rowType;

    @Schema(description = "Measure ID (trackingId)", example = "M-0001")
    private String measureId;

    @Schema(description = "계정 코드", example = "AC001")
    private String accountCode;

    @Schema(description = "계정명", example = "지급수수료(고정)")
    private String accountName;

    @Schema(description = "통화 코드", example = "KRW")
    private String currency;

    @Schema(description = "단위", example = "백만원")
    private String unit;

    @Schema(description = "연도 합계")
    private BigDecimal totalAmount;

    @Schema(description = "1월")
    private BigDecimal amountJan;
    @Schema(description = "2월")
    private BigDecimal amountFeb;
    @Schema(description = "3월")
    private BigDecimal amountMar;
    @Schema(description = "4월")
    private BigDecimal amountApr;
    @Schema(description = "5월")
    private BigDecimal amountMay;
    @Schema(description = "6월")
    private BigDecimal amountJun;
    @Schema(description = "7월")
    private BigDecimal amountJul;
    @Schema(description = "8월")
    private BigDecimal amountAug;
    @Schema(description = "9월")
    private BigDecimal amountSep;
    @Schema(description = "10월")
    private BigDecimal amountOct;
    @Schema(description = "11월")
    private BigDecimal amountNov;
    @Schema(description = "12월")
    private BigDecimal amountDec;

    public enum RowType {
        DATA, // 일반 데이터 행
        SUBTOTAL, // 계정별 소계 행
        TOTAL // 전체 합계 행 (기타KPI 제외)
    }
}
