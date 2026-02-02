package com.lge.winx.biz.measure.nodemeasure.api.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
/**
 * 패키지 내부 전용 DTO (외부에서 직접 사용하지 않음).
 */
@Schema(description = "승인 내역 DTO")
class ApprovalHistoryDto {

    @Schema(description = "승인 유형 코드", example = "LEVEL_UP")
    private String approvalTypeCode;

    @Schema(description = "승인 유형 이름", example = "레벨 상향")
    private String approvalTypeName;

    @Schema(description = "승인 상태 코드", example = "APPROVED")
    private String approvalStatusCode;

    @Schema(description = "승인 상태 이름", example = "승인 완료")
    private String approvalStatusName;

    @Schema(description = "요청자 ID", example = "10001")
    private String requesterId;

    @Schema(description = "요청자 이름", example = "홍길동")
    private String requesterName;

    @Schema(description = "요청일시", example = "2025-01-10T09:30:00")
    private String requestDateTime;

    @Schema(description = "승인/반려 처리자 ID", example = "10002")
    private String approverId;

    @Schema(description = "승인/반려 처리자 이름", example = "관리자")
    private String approverName;

    @Schema(description = "처리 일시", example = "2025-01-12T13:20:00")
    private String processedDateTime;

    @Schema(description = "코멘트", example = "승인 완료")
    private String comment;
}
