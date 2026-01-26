package com.lge.winx.old.feature.measure.approval.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class MyApprovalsDto {
    private Long id;
    private String measureId;
    private String name;
    private String creatorId;
    private String requesterId; // 승인 요청자 ID
    private String requesterName; // 승인 요청자 이름
    private Integer gateLevel; // Gate 단계 코드 (0: IL0, 1: IL1, 2: IL2, 3: IL3, 4: IL4)
    private String levelupActionName; // Levelup Action 이름 (common_measure_status.levelup_action_name: STARTED,
                                      // IDENTIFICATION, etc.)
    private String gateLevelName; // Gate 단계 이름 (common_measure_status.gate_level_name: IL0, IL1, IL2, IL3, IL4)
    private LocalDateTime requestDate;
    private String pmo; // PMO 승인자 ID (GATE1 승인 요청 시)
    private String controller; // Controller 승인자 ID (GATE2 이상 승인 요청 시)
    private String approverId; // 승인자 ID (GATE1: pmo, GATE2 이상: controller)
    private String approverName; // 승인자 이름
    private String finalApproverId; // 최종 승인자 ID (마지막으로 승인한 사람)
    private String finalApproverName; // 최종 승인자 이름
    // 1차, 2차, 3차 승인자 정보
    private String firstApproverId; // 1차 승인자 ID
    private String firstApproverName; // 1차 승인자 이름
    private Integer firstApproverStatusCode; // 1차 승인자 승인 상태 코드 (0: PENDING, 1: APPROVED, 2: REJECTED, 3: CANCELLED)
    private String secondApproverId; // 2차 승인자 ID
    private String secondApproverName; // 2차 승인자 이름
    private Integer secondApproverStatusCode; // 2차 승인자 승인 상태 코드 (0: PENDING, 1: APPROVED, 2: REJECTED, 3: CANCELLED)
    private String thirdApproverId; // 3차 승인자 ID
    private String thirdApproverName; // 3차 승인자 이름
    private Integer thirdApproverStatusCode; // 3차 승인자 승인 상태 코드 (0: PENDING, 1: APPROVED, 2: REJECTED, 3: CANCELLED)
    private Integer approvalStatusCode; // 승인 상태 코드 (0: PENDING, 1: APPROVED, 2: REJECTED, 3: CANCELLED)
    private String approvalStatusName; // 승인 상태 이름 (PENDING, APPROVED, REJECTED, CANCELLED)
    private Integer requestStatusCode; // 요청 상태 코드 (0: SUBMITTED, 1: IN_PROGRESS, 2: APPROVED, 3: REJECTED, 4:
                                       // CANCELLED)
    private String requestStatusName; // 요청 상태 이름 (SUBMITTED, IN_PROGRESS, APPROVED, REJECTED, CANCELLED)
    private LocalDateTime approvalDate; // 승인일
    private String comment; // 승인 요청 Comment
    private Integer myApprovalStatusCode; // 내 승인 상태 코드 (현재 로그인한 사용자의 승인 상태)
    private String myApprovalStatusName; // 내 승인 상태 이름
    private Long gateRequestId; // GateRequest ID (각 승인 요청의 고유 식별자)
    private Integer fromGateCode; // 승인 요청 시작 Gate Level 코드 (0: IL0, 1: IL1, 2: IL2, 3: IL3)
    private Integer toGateCode; // 승인 요청 목표 Gate Level 코드 (1: IL1, 2: IL2, 3: IL3, 4: IL4)
    private String fromGateLevelName; // 승인 요청 시작 Gate Level 이름 (common_measure_status.gate_level_name: IL0, IL1,
                                      // etc.)
    private String toGateLevelName; // 승인 요청 목표 Gate Level 이름 (common_measure_status.gate_level_name: IL1, IL2,
                                    // etc.)
}
