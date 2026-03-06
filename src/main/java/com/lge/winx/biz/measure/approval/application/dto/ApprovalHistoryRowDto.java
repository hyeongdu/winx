package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 승인 이력 1건의 "조회 전용" 데이터 (Persistence → Application).
 * 사용자 보강(이름/직책), 역할 해석(actorRoleCode/Name)은 서비스에서 수행.
 */
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalHistoryRowDto {
    private String approvalLogTypeCode;
    private String comment;
    /** 행위자 ID (reg_id) */
    private String actorId;
    private Long measureApprovalId;
    private Long measureApproverId;
    private LocalDateTime regDtm;
    /** 해당 이력이 속한 레벨 (to_measure_level_code) */
    private String toLevelCode;
    /** 승인 유형 코드 (measure_approval.approval_type_code: 00 레벨상향, 01 DROP, 02 권한이관) */
    private String approvalTypeCode;
}
