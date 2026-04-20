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

    @Schema(description = "Initiative ID. Measure IL0: 생략 시 기존 measure initiative. IL1 이상: 요청 필수")
    private Long initiativeId;

    @Schema(description = "Legal Entity 코드. IL0: null·공백이면 DB에 null 반영. IL1 이상: 요청 필수(의미 있는 값)")
    private String legalEntityCode;

    @Schema(description = "Cost Center 코드. null·공백이면 DB에 null 반영(선택)")
    private String costCenterCode;

    @Schema(description = "Department 코드. IL0: null·공백이면 DB에 null 반영. IL1 이상: 요청 필수")
    private String departmentCode;

    @Schema(description = "Measure Owner ID. IL0: 생략 시 initiative 동일하면 measure owner로 보강. IL1 이상: 요청 필수")
    private Long measureOwnerId;

    @Schema(description = "시작 연도. IL0: 생략 시 measure 기존값. IL1 이상: 요청 필수")
    private Integer startYear;

    @Schema(description = "종료 연도. IL0: 생략 시 measure 기존값. IL1 이상: 요청 필수")
    private Integer endYear;

    @NotBlank
    @Schema(description = "Measure Name")
    private String name;

    @Schema(description = "Measure Type 코드. IL0: null·공백이면 DB에 null 반영. IL1 이상: 요청 필수")
    private String measureTypeCode;

    @Schema(description = "Currency 코드 (KRW, USD, EUR). 미입력·무효 시 DB measure 통화, DB에도 없으면 KRW")
    private String currency;
}
