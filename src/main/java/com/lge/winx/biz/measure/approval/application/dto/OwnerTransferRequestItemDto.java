package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 권한이관 승인 요청(REQUEST) 상태인 건 한 건. Measure + 승인 신청일 + 이관받을 Owner ID. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OwnerTransferRequestItemDto {
    /** measure_approval.id */
    private Long approvalId;
    private Long measureId;
    private String measureTrackingId;
    private String measureName;
    private Long measureOwnerId;
    /** 이관받을 Owner ID (measure_owner_transfer_approval.to_owner_id) */
    private Long toOwnerId;
    private LocalDateTime requestDate;
    /** 사업 ID (조회·권한 검증용) */
    private Long nodeBusinessId;
    /** Measure 보안 여부 (node_measure.is_secure) */
    private Boolean isSecure;
}
