package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 승인 이력 1건 (application 레이어).
 * measure_approval_history 기반. measureId + level로 해당 레벨 승인 요청들에 대한 이력 전체.
 * 행위자 역할: Role enum 기준 actorRoleCode(role.code), actorRoleName(role.name).
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalHistoryItemDto {
    /** 승인 로그 유형 코드 (요청/승인/재검토 등)  */
    private String approvalLogTypeCode;
    /** 승인 로그 유형 명칭 (lang 파라미터에 따라 한글/영문) */
    private String approvalLogTypeName;
    private String comment;
    /** 행위자 ID (reg_id) */
    private String actorId;
    /** 행위자 이름 (reg_id로 사용자 조회) */
    private String actorName;
    /** 행위자 직책 (position_code, reg_id로 사용자 조회) */
    private String actorPosition;
    private LocalDateTime regDtm;
    /** 해당 행위가 속한 measure level code  -> toMeasureLevelCode  */
    private String measureLevelCode;
    /** 행위자 역할 코드 (Role.code, 예: 02 Measure Owner, 05 PMO) */
    private String actorRoleCode;
    /** 행위자 역할 명 (Role.name) */
    private String actorRoleName;
    /** 승인 유형 코드 (00 레벨상향, 01 DROP, 02 권한이관) */
    private String approvalTypeCode;
    /** 승인 유형 명칭 (lang에 따라 한글/영문) */
    private String approvalTypeCodeName;
}
