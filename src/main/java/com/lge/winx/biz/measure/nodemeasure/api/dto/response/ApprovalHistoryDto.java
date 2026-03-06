package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import com.lge.winx.biz.measure.approval.application.dto.ApprovalHistoryItemDto;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@Schema(description = "승인 내역 DTO")
public class ApprovalHistoryDto {

    @Schema(description = "승인 로그 유형 코드 (요청/승인/재검토 등)", example = "LEVEL_UP")
    private String approvalLogTypeCode;

    @Schema(description = "승인 로그 유형 명칭 (lang 파라미터에 따라 한글/영문)", example = "승인 요청")
    private String approvalLogTypeName;

    @Schema(description = "코멘트", example = "승인합니다.")
    private String comment;

    @Schema(description = "행위자 ID (reg_id)", example = "user01")
    private String actorId;

    @Schema(description = "행위자 이름 (reg_id로 사용자 조회)", example = "홍길동")
    private String actorName;

    @Schema(description = "행위자 직책 (position_code, reg_id로 사용자 조회)", example = "책임")
    private String actorPosition;

    @Schema(description = "등록 일시", example = "2026-02-09T10:30:00")
    private LocalDateTime regDtm;

    @Schema(description = "해당 행위가 속한 Measure Level 코드", example = "02")
    private String measureLevelCode;

    @Schema(description = "행위자 역할 코드 (예: 02 Measure Owner, 05 PMO)", example = "02")
    private String actorRoleCode;

    @Schema(description = "행위자 역할 명", example = "Measure Owner")
    private String actorRoleName;

    @Schema(description = "승인 유형 코드 (00 레벨상향, 01 DROP, 02 권한이관)", example = "00")
    private String approvalTypeCode;

    @Schema(description = "승인 유형 명칭 (lang에 따라 한글/영문)", example = "레벨 상향")
    private String approvalTypeCodeName;

    public static ApprovalHistoryDto from(ApprovalHistoryItemDto item) {
        ApprovalHistoryDto dto = new ApprovalHistoryDto();
        dto.setApprovalLogTypeCode(item.getApprovalLogTypeCode());
        dto.setApprovalLogTypeName(item.getApprovalLogTypeName());
        dto.setComment(item.getComment());
        dto.setActorId(item.getActorId());
        dto.setActorName(item.getActorName());
        dto.setActorPosition(item.getActorPosition());
        dto.setRegDtm(item.getRegDtm());
        dto.setMeasureLevelCode(item.getMeasureLevelCode());
        dto.setActorRoleCode(item.getActorRoleCode());
        dto.setActorRoleName(item.getActorRoleName());
        dto.setApprovalTypeCode(item.getApprovalTypeCode());
        dto.setApprovalTypeCodeName(item.getApprovalTypeCodeName());
        return dto;
    }

}
