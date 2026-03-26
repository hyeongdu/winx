package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import java.math.BigDecimal;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Potential 수정 이력 상세 응답 DTO")
public class PotentialDetailHistoryItemResponse {

    @Schema(description = "ID")
    private Long id;

    @Schema(description = "계정 명")
    private String accountName;

    @Schema(description = "기준 연도")
    private Integer year;

    @Schema(description = "버전")
    private Integer version;

    @Schema(description = "1월 금액")
    private BigDecimal amountJan;
    @Schema(description = "1월 변경 여부")
    private Boolean isChangedJan;

    @Schema(description = "2월 금액")
    private BigDecimal amountFeb;
    @Schema(description = "2월 변경 여부")
    private Boolean isChangedFeb;

    @Schema(description = "3월 금액")
    private BigDecimal amountMar;
    @Schema(description = "3월 변경 여부")
    private Boolean isChangedMar;

    @Schema(description = "4월 금액")
    private BigDecimal amountApr;
    @Schema(description = "4월 변경 여부")
    private Boolean isChangedApr;

    @Schema(description = "5월 금액")
    private BigDecimal amountMay;
    @Schema(description = "5월 변경 여부")
    private Boolean isChangedMay;

    @Schema(description = "6월 금액")
    private BigDecimal amountJun;
    @Schema(description = "6월 변경 여부")
    private Boolean isChangedJun;

    @Schema(description = "7월 금액")
    private BigDecimal amountJul;
    @Schema(description = "7월 변경 여부")
    private Boolean isChangedJul;

    @Schema(description = "8월 금액")
    private BigDecimal amountAug;
    @Schema(description = "8월 변경 여부")
    private Boolean isChangedAug;

    @Schema(description = "9월 금액")
    private BigDecimal amountSep;
    @Schema(description = "9월 변경 여부")
    private Boolean isChangedSep;

    @Schema(description = "10월 금액")
    private BigDecimal amountOct;
    @Schema(description = "10월 변경 여부")
    private Boolean isChangedOct;

    @Schema(description = "11월 금액")
    private BigDecimal amountNov;
    @Schema(description = "11월 변경 여부")
    private Boolean isChangedNov;

    @Schema(description = "12월 금액")
    private BigDecimal amountDec;
    @Schema(description = "12월 변경 여부")
    private Boolean isChangedDec;

    @Schema(description = "합계 금액")
    private BigDecimal totalAmount;
    @Schema(description = "합계 변경 여부")
    private Boolean isChangedTotalAmount;

    public static PotentialDetailHistoryItemResponse from(MeasurePotentialDetailHistory entity, String accountName) {
        return PotentialDetailHistoryItemResponse.builder()
                .id(entity.getId())
                .accountName(accountName)
                .year(entity.getYear())
                // TODO: remove legacy detail_history.version from response contract.
                .version(null)
                .amountJan(entity.getAmountJan())
                .isChangedJan(entity.getIsChangedJan())
                .amountFeb(entity.getAmountFeb())
                .isChangedFeb(entity.getIsChangedFeb())
                .amountMar(entity.getAmountMar())
                .isChangedMar(entity.getIsChangedMar())
                .amountApr(entity.getAmountApr())
                .isChangedApr(entity.getIsChangedApr())
                .amountMay(entity.getAmountMay())
                .isChangedMay(entity.getIsChangedMay())
                .amountJun(entity.getAmountJun())
                .isChangedJun(entity.getIsChangedJun())
                .amountJul(entity.getAmountJul())
                .isChangedJul(entity.getIsChangedJul())
                .amountAug(entity.getAmountAug())
                .isChangedAug(entity.getIsChangedAug())
                .amountSep(entity.getAmountSep())
                .isChangedSep(entity.getIsChangedSep())
                .amountOct(entity.getAmountOct())
                .isChangedOct(entity.getIsChangedOct())
                .amountNov(entity.getAmountNov())
                .isChangedNov(entity.getIsChangedNov())
                .amountDec(entity.getAmountDec())
                .isChangedDec(entity.getIsChangedDec())
                .totalAmount(entity.getTotalAmount())
                .isChangedTotalAmount(entity.getIsChangedTotalAmount())
                .build();
    }
}
