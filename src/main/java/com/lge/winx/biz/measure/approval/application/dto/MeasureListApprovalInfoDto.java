package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Measure 목록용 승인 정보 (레벨상향 승인일·DROP 승인일).
 * <p>
 * measureId + measureLevelCode 기준으로, 해당 레벨로의 레벨상향 승인일(levelApprovalDtm)과
 * 해당 레벨에서 DROP 승인된 날짜(dropApprovalDtm)를 담는다.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MeasureListApprovalInfoDto {

    private Long measureId;
    private String measureLevelCode;
    /** 레벨상향 승인에서 to_measure_level_code가 해당 레벨인 건의 승인일시 */
    private LocalDateTime levelApprovalDtm;
    /** measure_level_code가 해당 레벨인 DROP 승인 건의 승인일시 */
    private LocalDateTime dropApprovalDtm;
}
