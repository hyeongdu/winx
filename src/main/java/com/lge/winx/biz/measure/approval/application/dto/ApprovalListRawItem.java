package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 승인 목록 한 행의 원시 데이터 (Persistence → Application 전달용).
 * <p>
 * Adapter에서 조회한 ID·코드·일시만 담고, 한글명·사용자 이름 등은 Application에서 보강한다.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalListRawItem {

    private Long requestId;
    private Long approvalId;
    private Long businessId;
    private Long measureId;
    private String measureTrackingId;
    private String measureName;
    private String comment;
    private String approverComment;
    private Long measureOwnerId;
    /** Measure 부서 코드 (node_measure.department_code) */
    private String measureDepartmentCode;
    /** 레벨상향 시 from 레벨 코드 (요청 레벨 표시용) */
    private String fromMeasureLevelCode;
    /** 레벨상향 시 to 레벨 코드 (요청 레벨 표시용) */
    private String toMeasureLevelCode;
    /** Measure의 "현재" 레벨 코드 (node_measure.measure_level_code) */
    private String nodeMeasureCurrentLevelCode;
    private String approvalTypeCode;
    private String approvalStatusCode;
    /** 화면 표시용 승인자 사용자 ID (이름/직급은 Application에서 User 조회 후 보강) */
    private Long displayApproverUserId;
    /** 이 measure에 대한 조회자(context user)의 노출용 역할. UI 단계별 노출 제어용. OWNER/CONTROLLER/LEADER/BOARD_COACH */
    private String viewerRoleOnMeasure;
    /** 현재(또는 마지막) 승인자의 approval_order. UI에서 controller=1만, leader=2,3만 노출 등에 사용 */
    private Integer currentApproverOrder;
    /** 최초 요청일 (measure_approval.request_date) */
    private LocalDateTime requestDate;
    /** 표시 중인 승인자 행의 요청일 (measure_approver.requested_date). PMO/Admin/Owner/BoardCoach=현재 대기자, Controller/Leader=자기 차례 행 */
    private LocalDateTime approverRequestedDate;
    private LocalDateTime approvedDate;
    /** 해당 measure의 Board Coach 사용자 ID (node_measure.board_coach_id) */
    private Long boardCoachId;
    /** 해당 measure의 PMO 사용자 ID (node_measure.pmo_id) */
    private Long pmoId;
    /** 해당 measure의 Module Controller 사용자 ID (node_measure.module_controller_id) */
    private Long moduleControllerId;
    /** 해당 measure의 Module Leader 사용자 ID (node_measure.module_leader_id) */
    private Long moduleLeaderId;
    /** node_measure.is_secure */
    private Boolean isSecure;
}
