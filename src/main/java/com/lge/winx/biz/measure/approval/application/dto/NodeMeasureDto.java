package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Measure(node_measure) 정보 DTO.
 * application/port 레이어에서 사용. measure usecase 반환값 또는 조회 결과.
 * API 응답 시에는 NodeMeasureResponse로 변환하여 반환.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NodeMeasureDto {
    private Long id;
    private Long nodeBusinessId;
    private String trackingId;
    private String name;
    private String description;
    private String measureLevelCode;
    private Long nodeInitiativeId;
    private String measureTypeCode;
    private String measureLegalEntityCode;
    private String measureCostCenterCode;
    private String measureAccountCode;
    private Long measureOwnerId;
    private Long pmoId;
    private Long moduleLeaderId;
    private Long moduleControllerId;
    private Long boardCoachId;
    private String measureStatusCode;
    private String measureFrequencyCode;
    private String measureCustomizedCode;
    private String assumptionOfMeasure;
    private Integer startYear;
    private Integer endYear;
    private Boolean isActive;
    private String regId;
    private LocalDateTime regDtm;
    private String updId;
    private LocalDateTime updDtm;
}
