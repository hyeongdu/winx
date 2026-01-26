package com.lge.winx.old.feature.measure.approval.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ApprovalDto {
    private Long id;
    private Long measureId;
    private String approvalStage; // GATE0->GATE1, GATE1->GATE2, GATE2->GATE3, GATE3->GATE4
    private Integer approvalStep; // 승인 단계: GATE1->GATE2는 1, GATE2->GATE3 및 GATE3->GATE4는 2
    private String approverId;
    private String approverName;
    private String requesterId; // 승인 요청자 ID
    private String requesterName; // 승인 요청자 이름
    private LocalDateTime approvalDate;
    private Integer statusCode; // 승인 상태 코드 (0: PENDING, 1: APPROVED, 2: REJECTED, 3: CANCELLED) -
                                // gate_approvers.approval_status_code
    private String statusName; // 승인 상태 이름 (PENDING, APPROVED, REJECTED, CANCELLED) - gate_approvers
    private Integer requestStatusCode; // 요청 상태 코드 (0: SUBMITTED, 1: IN_PROGRESS, 2: APPROVED, 3: REJECTED, 4:
                                       // CANCELLED) - gate_requests.request_status_code
    private String requestStatusName; // 요청 상태 이름 (SUBMITTED, IN_PROGRESS, APPROVED, REJECTED, CANCELLED) -
                                      // gate_requests
    private Integer totalApprovers; // 전체 승인자 수 (해당 gate_request의 총 approver 수)
    private Integer approvedCount; // 승인 완료된 승인자 수
    private Integer requestRound; // 승인 요청 라운드 번호 (gate_requests.request_round)
    private String comment;
}
