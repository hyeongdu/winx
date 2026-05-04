package com.lge.winx.biz.measure.approval.application.dto;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * 승인 목록 한 행 DTO.
 * <p>
 * 승인 조회 화면 테이블의 한 행에 대응하며, 승인/재검토/승인취소 등 액션 호출 시 필요한 ID(requestId, approvalId)를 포함.
 * 요청 레벨, 승인자(또는 승인대기자), Measure Owner, 요청일/승인자
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ApprovalListItemDto {

    /** 승인 요청 ID (measure_approval.id). 승인/재검토/승인취소 API 호출 시 필수 전달 */
    private Long requestId;
    /** 승인자 행 ID (measure_approver.id). 해당 승인자에게 액션(승인/재검토 등) 수행 시 전달용. 완료 건이면 null일 수 있음 */
    private Long approvalId;

    /** 사업 ID (node_business.id) */
    private Long businessId;
    /** 메저 ID (node_measure.id) */
    private Long measureId;
    /** 메저 추적 ID (node_measure.tracking_id). 화면에서 메저 식별·링크용 */
    private String measureTrackingId;
    /** 메저 명 (node_measure.name) */
    private String measureName;
    /** 승인 요청 코멘트 (measure_approval.comment). 요청자가 남긴 요청 사유 등 */
    private String comment;
    /** 승인자 코멘트 (measure_approver.comment). 미완료 시 현재 승인대기자 코멘트, 최종 승인 시 실제 승인한 사람의 코멘트 */
    private String approverComment;
    /** (예약) 부서명. 현재는 null로 내려줌 */
    private String departmentName;
    /** Measure 부서 코드 (node_measure.department_code) */
    private String measureDepartmentCode;
    /** Measure 부서 명 (com_code.department_code 명) */
    private String measureDepartmentName;
    /** Measure Owner 부서 코드 (user.department_code) */
    private String measureOwnerDepartment;
    /** Measure Owner 사용자 ID */
    private Long measureOwnerId;
    /** Measure Owner 이름 */
    private String measureOwnerName;
    /** Measure Owner 직급 코드 (user.position_code) */
    private String measureOwnerTitleCode;
    /** Measure Owner 직급 명 (com_code.position_code 명) */
    private String measureOwnerTitleName;

    /** 요청구분 코드 (00:레벨상향, 01:DROP, 02:권한이관) */
    private String approvalTypeCode;
    /** 요청구분 한글명 */
    private String approvalTypeName;
    /** 요청 시점 레벨 코드 (measure_approval.measure_level_code). 레벨업=from, DROP/권한이관=그때의 레벨 */
    private String fromMeasureLevelCode;
    /** 요청 시점 레벨 명 (measure_level.gate_level_name). DROP/권한이관 시 이 값으로 표시 */
    private String fromMeasureLevelName;
    /** 목표 레벨 코드 (measure_level_approval.to_measure_level_code). 레벨업 시에만 값 있음 */
    private String toMeasureLevelCode;
    /** 목표 레벨 명 (measure_level.gate_level_name). 레벨업 시에만 값 있음 */
    private String toMeasureLevelName;

    /** 해당 measure의 현재 레벨 (node_measure.measure_level_code → 게이트 레벨명(ILx)로 변환된 값) */
    private String nodeMeasureCurrentLevel;
    /** 해당 measure의 현재 레벨 코드 (node_measure.measure_level_code 원본) */
    private String nodeMeasureCurrentLevelCode;

    /** 승인상태 코드 (00:요청, 01:승인, 03:재검토, 04:승인취소). 요청취소(02) 건은 조회 대상 아님 */
    private String approvalStatusCode;
    /** 승인상태 한글명 */
    private String approvalStatusName;

    /** 화면에 표시하는 승인자 사용자 ID (최종 승인 시 actualApproverId, 미완료 시 승인대기자 approverId) */
    private Long currentApproverId;
    /** 화면에 표시하는 승인자 이름 */
    private String currentApproverName;
    /** 화면에 표시하는 승인자 직급 코드 (user.position_code) */
    private String currentApproverTitleCode;
    /** 화면에 표시하는 승인자 직급 명 (com_code.position_code 명) */
    private String currentApproverTitleName;

    /** 최초 요청일 (measure_approval.request_date) */
    private LocalDateTime requestDate;
    /** 표시 중인 승인자 행의 요청일 (measure_approver.requested_date). 역할별: PMO/Admin/Owner/BoardCoach=approval_order 최대(현재 대기자), Controller/Leader=자기 차례 행 */
    private LocalDateTime approverRequestedDate;
    /** 승인일 (measure_approval.approved_date). 최종 승인 완료 시 값 존재 */
    private LocalDateTime approvedDate;

    /** 이 measure에 대한 조회자 역할 코드 (Role.code: 01~04). UI 단계별 노출 제어용. API 응답에는 미노출. */
    private String viewerRoleOnMeasure;
    /** 현재 승인 단계(approval_order). UI에서 controller=1만, leader=2,3만 노출 등에 사용 */
    private Integer currentApproverOrder;
    /** 해당 measure의 Board Coach 사용자 ID */
    private Long boardCoachId;
    /** 해당 measure의 PMO 사용자 ID */
    private Long pmoId;
    /** 해당 measure의 Module Controller 사용자 ID */
    private Long moduleControllerId;
    /** 해당 measure의 Module Leader 사용자 ID */
    private Long moduleLeaderId;
    /** Measure 보안 여부 (node_measure.is_secure) */
    private Boolean isSecure;
}
