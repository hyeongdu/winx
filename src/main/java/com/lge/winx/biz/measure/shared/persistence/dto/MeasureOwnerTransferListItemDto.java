package com.lge.winx.biz.measure.shared.persistence.dto;

import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Measure 소유자 이관 대상 목록 조회용 한 건 DTO.
 * <p>
 * nodeInitiativeId로 InitiativeContext 조회 후 모듈/워크스트림/프로젝트/이니셔티브명 보강.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@ToString
public class MeasureOwnerTransferListItemDto {
    private Long id;
    private String trackingId;
    private String name;
    private String measureLevelCode;
    private String measureStatusCode;
    private Long measureOwnerId;
    private Long nodeInitiativeId;
    /** node_measure.is_secure */
    private Boolean isSecure;
    private LocalDateTime regDtm;
    private LocalDateTime updDtm;
}
