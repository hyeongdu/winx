package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.common.api.dto.ComCodeResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@Schema(description = "실행 Potential 수정 이력 응답 DTO")
public class PotentialHistoryItemResponse {

    @Schema(description = "버전")
    private Integer version;

    @Schema(description = "관리 차수")
    private Integer trackingId;

    @Schema(description = "계정 코드")
    private String measureAccountCode;

    @Schema(description = "계정 명")
    private String measureAccountName;

    @Schema(description = "수정 유형 (최초등록, 수정 등)")
    private ComCodeResponse potentialChangeType;

    @Schema(description = "수정 일시")
    private LocalDateTime modifiedAt;

    @Schema(description = "수정자 이름 (회원명)")
    private String modifiedBy;

    @Schema(description = "기준 연도")
    private Integer year;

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
}
