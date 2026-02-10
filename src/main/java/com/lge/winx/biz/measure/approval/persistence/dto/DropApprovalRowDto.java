package com.lge.winx.biz.measure.approval.persistence.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * DROP 승인 조회 결과 한 행: (measureId, measureLevelCode, approvedDate).
 */
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class DropApprovalRowDto {

    private Long measureId;
    private String measureLevelCode;
    private LocalDateTime approvedDate;
}
