package com.lge.winx.old.feature.measure.approval.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 승인 요청 이력 계층 구조 DTO
 * gate_requests 정보와 하위에 gate_approvers 정보를 포함
 */
@Data
@JsonInclude(JsonInclude.Include.ALWAYS)
public class ApprovalHistoryDto {
    // GateRequest 정보
    private Long id; // gate_requests.id
    private Long measureId;
    private String approvalStage; // IL0->IL1, IL1->IL2, etc.
    private Integer requestRound; // 승인 요청 라운드 번호
    private String requesterId; // 승인 요청자 ID
    private String requesterName; // 승인 요청자 이름
    private LocalDateTime approvalDate; // 요청일 (submittedDate)
    private Integer requestStatusCode; // 요청 상태 코드 (0: SUBMITTED, 1: IN_PROGRESS, 2: APPROVED, 3: REJECTED, 4:
                                       // CANCELLED)
    private String requestStatusName; // 요청 상태 이름
    private Integer totalApprovers; // 전체 승인자 수
    private Integer approvedCount; // 승인 완료된 승인자 수
    private String comment; // 요청 Comment

    // GateApprovers 정보 (하위 배열)
    private List<ApprovalDto> approvers = new ArrayList<>();
}
