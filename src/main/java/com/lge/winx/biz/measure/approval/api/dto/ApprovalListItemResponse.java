package com.lge.winx.biz.measure.approval.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 승인 목록 한 행 API 응답 DTO.
 * <p>
 * 승인 조회 화면 테이블 한 행. entity명+id 조합 (measureApprovalId, measureApproverId, measureId 등).
 * 화면 표시용 승인자 정보는 approverUserId, approverUserName, approverUserTitle 로 노출.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "승인 목록 한 행 (요청/승인 ID, 메저·Owner·승인자 정보, 요청구분·승인상태·일자)")
public class ApprovalListItemResponse {

    @Schema(description = "승인 요청 ID (measure_approval.id). 승인/재검토/승인취소 API 호출 시 필수 전달", example = "1")
    private Long measureApprovalId;
    @Schema(description = "승인자 행 ID (measure_approver.id). 해당 승인자에게 액션 수행 시 전달. 완료 건이면 null", example = "10")
    private Long measureApproverId;

    @Schema(description = "사업 ID (node_business.id)", example = "1")
    private Long businessId;
    @Schema(description = "메저 ID (node_measure.id)", example = "100")
    private Long measureId;
    @Schema(description = "메저 추적 ID (node_measure.tracking_id). 화면에서 메저 식별·링크용")
    private String measureTrackingId;
    @Schema(description = "메저 명 (node_measure.name)")
    private String measureName;
    @Schema(description = "승인 요청 코멘트 (measure_approval.comment). 요청자가 남긴 요청 사유 등")
    private String comment;
    @Schema(description = "승인자 코멘트 (measure_approver.comment). 미완료 시 현재 승인대기자, 최종 승인 시 실제 승인자 코멘트")
    private String approverComment;
    @Schema(description = "Measure 부서 (department_code 명칭)")
    private String measureDepartment;
    @Schema(description = "Measure Owner 부서명 (user.department_code -> department.name)")
    private String measureOwnerDepartment;
    @Schema(description = "Measure Owner 부서 코드 (user.department_code)")
    private String measureOwnerDepartmentCode;
    @Schema(description = "Measure Owner 사용자 ID", example = "1000")
    private Long measureOwnerId;
    @Schema(description = "Measure Owner 이름")
    private String measureOwnerName;
    @Schema(description = "Measure Owner 직급 코드 (user.position_code)", example = "01")
    private String measureOwnerTitleCode;
    @Schema(description = "Measure Owner 직급 명 (com_code.position_code 명)")
    private String measureOwnerTitleName;

    @Schema(description = "요청구분 코드 (00:레벨상향, 01:DROP, 02:권한이관)", example = "00")
    private String approvalTypeCode;
    @Schema(description = "요청구분 한글명")
    private String approvalTypeName;
    @Schema(description = "요청 시점 레벨 코드", example = "01")
    private String fromMeasureLevelCode;
    @Schema(description = "요청 시점 레벨 명", example = "IL1")
    private String fromMeasureLevelName;
    @Schema(description = "목표 레벨 코드. 레벨업 시에만 값 있음", example = "02")
    private String toMeasureLevelCode;
    @Schema(description = "목표 레벨  명. 레벨업 시에만 값 있음", example = "IL2")
    private String toMeasureLevelName;

    @Schema(description = "해당 measure의 현재 레벨 (node_measure.measure_level_code 기반). 게이트 레벨명(예: IL2)로 내려감", example = "IL2")
    private String nodeMeasureCurrentLevel;
    @Schema(description = "해당 measure의 현재 레벨 코드 (node_measure.measure_level_code 원본)", example = "02")
    private String nodeMeasureCurrentLevelCode;

    @Schema(description = "승인상태 코드 (00:요청, 01:승인, 03:재검토, 04:승인취소)", example = "00")
    private String approvalStatusCode;
    @Schema(description = "승인상태 한글명")
    private String approvalStatusName;

    @Schema(description = "승인자 사용자 ID (member_no). 최종 승인 시 actualApproverId, 미완료 시 승인대기자", example = "2000")
    private Long approverUserId;
    @Schema(description = "승인자 이름")
    private String approverUserName;
    @Schema(description = "승인자 직급 코드 (user.position_code)", example = "01")
    private String approverUserTitleCode;
    @Schema(description = "승인자 직급 명 (com_code.position_code 명)")
    private String approverUserTitleName;

    @Schema(description = "최초 요청일 (measure_approval.request_date)")
    private LocalDateTime requestDate;
    @Schema(description = "표시 중인 승인자 행의 요청일 (measure_approver.requested_date)")
    private LocalDateTime approverRequestedDate;
    @Schema(description = "승인일 (measure_approval.approved_date)")
    private LocalDateTime approvedDate;

    @Schema(description = "해당 measure의 Board Coach 사용자 ID (node_measure.board_coach_id)", example = "3000")
    private Long boardCoachId;
    @Schema(description = "해당 measure의 PMO 사용자 ID (node_measure.pmo_id)", example = "3001")
    private Long pmoId;
    @Schema(description = "해당 measure의 Module Controller 사용자 ID (node_measure.module_controller_id)", example = "3002")
    private Long moduleControllerId;
    @Schema(description = "해당 measure의 Module Leader 사용자 ID (node_measure.module_leader_id)", example = "3003")
    private Long moduleLeaderId;
    @Schema(description = "Measure 보안 여부 (node_measure.is_secure)")
    private Boolean isSecure;

    /**
     * Application 계층 DTO를 API 응답 DTO로 변환.
     */
    public static ApprovalListItemResponse from(
            com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto dto) {
        if (dto == null) {
            return null;
        }
        return ApprovalListItemResponse.builder()
                .measureApprovalId(dto.getRequestId())
                .measureApproverId(dto.getApprovalId())
                .businessId(dto.getBusinessId())
                .measureId(dto.getMeasureId())
                .measureTrackingId(dto.getMeasureTrackingId())
                .measureName(dto.getMeasureName())
                .comment(dto.getComment())
                .approverComment(dto.getApproverComment())
                .measureDepartment(dto.getMeasureDepartmentName() != null ? dto.getMeasureDepartmentName() : dto.getMeasureDepartmentCode())
                // 기존 필드(`measureOwnerDepartment`)는 프론트 호환을 위해 "명칭"으로 내보낸다.
                .measureOwnerDepartment(dto.getDepartmentName() != null ? dto.getDepartmentName() : dto.getMeasureOwnerDepartment())
                .measureOwnerDepartmentCode(dto.getMeasureOwnerDepartment())
                .measureOwnerId(dto.getMeasureOwnerId())
                .measureOwnerName(dto.getMeasureOwnerName())
                .measureOwnerTitleCode(dto.getMeasureOwnerTitleCode())
                .measureOwnerTitleName(dto.getMeasureOwnerTitleName())
                .approvalTypeCode(dto.getApprovalTypeCode())
                .approvalTypeName(dto.getApprovalTypeName())
                .fromMeasureLevelCode(dto.getFromMeasureLevelCode())
                .fromMeasureLevelName(dto.getFromMeasureLevelName())
                .toMeasureLevelCode(dto.getToMeasureLevelCode())
                .toMeasureLevelName(dto.getToMeasureLevelName())
                .nodeMeasureCurrentLevel(dto.getNodeMeasureCurrentLevel())
                .nodeMeasureCurrentLevelCode(dto.getNodeMeasureCurrentLevelCode())
                .approvalStatusCode(dto.getApprovalStatusCode())
                .approvalStatusName(dto.getApprovalStatusName())
                .approverUserId(dto.getCurrentApproverId())
                .approverUserName(dto.getCurrentApproverName())
                .approverUserTitleCode(dto.getCurrentApproverTitleCode())
                .approverUserTitleName(dto.getCurrentApproverTitleName())
                .requestDate(dto.getRequestDate())
                .approverRequestedDate(dto.getApproverRequestedDate())
                .approvedDate(dto.getApprovedDate())
                .boardCoachId(dto.getBoardCoachId())
                .pmoId(dto.getPmoId())
                .moduleControllerId(dto.getModuleControllerId())
                .moduleLeaderId(dto.getModuleLeaderId())
                .isSecure(dto.getIsSecure())
                .build();
    }
}
