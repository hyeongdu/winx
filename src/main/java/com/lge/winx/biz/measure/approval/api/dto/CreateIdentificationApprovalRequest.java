package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.ToString;

@Getter
@ToString
@Schema(description = "IDENTIFICATION(IL1) 승인 요청 — 식별 GATE 단계")
public class CreateIdentificationApprovalRequest {

    @Schema(description = "Measure ID - 기존 measure 존재 시 API에서 넘김 (재승인 요청 등)", example = "1")
    private Long nodeMeasureId;

    @NotNull
    @Schema(description = "Initiative ID", example = "1")
    private Long nodeInitiativeId;

    @NotNull
    @Schema(description = "Measure Name (과제명)", example = "과제명을 입력하세요")
    private String name;

    @Schema(description = "Measure Type Code (과제유형)", example = "MT0002")
    private String measureTypeCode;

    @Schema(description = "Legal Entity Code", example = "LE0001")
    private String measureLegalEntityCode;

    @Schema(description = "Cost Center Code", example = "CC0003")
    private String measureCostCenterCode;

    @NotNull
    @Schema(description = "Measure Owner ID", example = "1")
    private Long measureOwnerId;

    @Schema(description = "시작 연도", example = "2024")
    private Integer startYear;

    @Schema(description = "종료 연도", example = "2025")
    private Integer endYear;

    @Schema(description = "승인 요청 코멘트", example = "IDENTIFICATION(IL1) 승인 요청 사유를 입력합니다.")
    private String comment;
}
