package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Measure(node_measure) 정보 응답 DTO.
 * 승인 요청 플로우: 승인 요청 → measure 등록(measure usecase) → 승인 요청 처리 후,
 * measure 등록 결과(또는 기존 measure)를 이 DTO 형태로 반환한다.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Measure(node_measure) 정보 응답")
public class NodeMeasureResponse {

    @Schema(description = "Measure ID")
    private Long id;

    @Schema(description = "Node Business ID")
    private Long nodeBusinessId;

    @Schema(description = "Tracking ID")
    private String trackingId;

    @Schema(description = "과제명")
    private String name;

    @Schema(description = "설명")
    private String description;

    @Schema(description = "Measure 레벨 코드")
    private String measureLevelCode;

    @Schema(description = "Node Initiative ID")
    private Long nodeInitiativeId;

    @Schema(description = "Measure 유형 코드")
    private String measureTypeCode;

    @Schema(description = "Legal Entity 코드")
    private String measureLegalEntityCode;

    @Schema(description = "Cost Center 코드")
    private String measureCostCenterCode;

    @Schema(description = "Measure Account 코드")
    private String measureAccountCode;

    @Schema(description = "Measure Owner ID")
    private Long measureOwnerId;

    @Schema(description = "PMO ID")
    private Long pmoId;

    @Schema(description = "Module Leader ID")
    private Long moduleLeaderId;

    @Schema(description = "Module Controller ID")
    private Long moduleControllerId;

    @Schema(description = "Board Coach ID")
    private Long boardCoachId;

    @Schema(description = "Measure 상태 코드")
    private String measureStatusCode;

    @Schema(description = "Measure 주기 코드")
    private String measureFrequencyCode;

    @Schema(description = "Measure 맞춤 코드")
    private String measureCustomizedCode;

    @Schema(description = "가정/전제")
    private String assumptionOfMeasure;

    @Schema(description = "시작 연도")
    private Integer startYear;

    @Schema(description = "종료 연도")
    private Integer endYear;

    @Schema(description = "활성 여부")
    private Boolean isActive;

    @Schema(description = "등록자 ID")
    private String regId;

    @Schema(description = "등록 일시")
    private LocalDateTime regDtm;

    @Schema(description = "수정자 ID")
    private String updId;

    @Schema(description = "수정 일시")
    private LocalDateTime updDtm;
}
