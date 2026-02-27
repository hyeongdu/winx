package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** 권한이관 승인 요청(REQUEST) 상태인 건 한 건. Measure + 승인 신청일. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OwnerTransferRequestItemDto {
    private Long measureId;
    private String measureTrackingId;
    private String measureName;
    private Long measureOwnerId;
    private LocalDateTime requestDate;
}
