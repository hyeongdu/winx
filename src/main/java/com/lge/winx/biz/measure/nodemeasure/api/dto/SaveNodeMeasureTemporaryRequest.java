package com.lge.winx.biz.measure.nodemeasure.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "IL0 Measure 임시저장 (measure 기본 정보만)")
public class SaveNodeMeasureTemporaryRequest {

    @NotNull
    @Schema(description = "Measure ID")
    private Long measureId;

    @Schema(description = "Initiative ID")
    private Long initiativeId;

    @Schema(description = "Legal Entity 코드")
    private String legalEntityCode;

    @Schema(description = "Cost Center 코드. 미입력 시 DB 기존값 유지, 요청·DB 모두 없으면 null 유지")
    private String costCenterCode;

    @Schema(description = "Department 코드. Measure IL0: 선택(미입력·공백 시 DB 기존값 유지). Measure IL1 이상: 요청 필수")
    private String departmentCode;

    @Schema(description = "Measure Owner ID")
    private Long measureOwnerId;

    @Schema(description = "시작 연도")
    private Integer startYear;

    @Schema(description = "종료 연도")
    private Integer endYear;

    @NotBlank
    @Schema(description = "Measure Name")
    private String name;

    @Schema(description = "Measure Type 코드")
    private String measureTypeCode;

    @Schema(description = "Currency 코드 (KRW, USD, EUR). 미입력·무효 시 DB measure 통화, DB에도 없으면 KRW")
    private String currency;
}
