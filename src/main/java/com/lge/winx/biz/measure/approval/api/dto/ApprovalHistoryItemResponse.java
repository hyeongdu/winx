package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 승인 이력 1건 응답 DTO.
 * measure_approval_history + reg_id로 사용자 정보 매칭.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "승인 이력 1건 (승인유형, 사용자정보, comment, 날짜)")
public class ApprovalHistoryItemResponse {

    @Schema(description = "승인 로그 유형 코드 (요청/승인/요청취소/재검토/승인취소)")
    private String approvalLogTypeCode;

    @Schema(description = "승인 로그 유형명")
    private String approvalLogTypeName;

    @Schema(description = "등록자 부서 (reg_id로 사용자 매칭)")
    private String userDept;

    @Schema(description = "등록자 직급 (reg_id로 사용자 매칭)")
    private String userPosition;

    @Schema(description = "등록자 이름 (reg_id로 사용자 매칭)")
    private String userName;

    @Schema(description = "approval/approver 관련 코멘트")
    private String comment;

    @Schema(description = "등록 일시")
    private LocalDateTime regDtm;
}
