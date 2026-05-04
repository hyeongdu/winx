package com.lge.winx.biz.measure.approval.application.mapper;

import com.lge.winx.account.user.persistence.entity.User;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListItemDto;
import com.lge.winx.biz.measure.approval.application.dto.ApprovalListRawItem;
import com.lge.winx.common.enums.ComApprovalStatusCode;
import com.lge.winx.common.enums.ComApprovalTypeCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import java.util.Map;
import java.util.Optional;

/**
 * 승인 목록 원시 데이터(RawItem)를 화면용 DTO(ApprovalListItemDto)로 변환.
 * <p>
 * 코드→한글명 변환, 사용자 ID→이름·직급·부서 보강 등 Application 계층의 표현 로직을 담당.
 * </p>
 */
public final class ApprovalListItemMapper {

    private ApprovalListItemMapper() {
    }

    /**
     * RawItem + 사용자 맵으로 화면용 DTO 생성.
     *
     * @param raw     Adapter에서 조회한 원시 행 데이터
     * @param userMap 사용자 ID → User (이름·직급·부서 보강용)
     */
    public static ApprovalListItemDto toDto(
            ApprovalListRawItem raw,
            Map<Long, User> userMap,
            String lang) {
        boolean forEn = lang != null && lang.toLowerCase().startsWith("en");

        String approvalTypeName = Optional.ofNullable(raw.getApprovalTypeCode())
                .flatMap(ApprovalListItemMapper::safeFromApprovalTypeCode)
                .map(forEn ? ComApprovalTypeCode::getNameEn : ComApprovalTypeCode::getName)
                .orElse(raw.getApprovalTypeCode());
        String approvalStatusName = Optional.ofNullable(raw.getApprovalStatusCode())
                .flatMap(ApprovalListItemMapper::safeFromApprovalStatusCode)
                .map(ComApprovalStatusCode::getName)
                .orElse(raw.getApprovalStatusCode());
        String fromMeasureLevelName = Optional.ofNullable(raw.getFromMeasureLevelCode())
                .flatMap(ApprovalListItemMapper::safeFromMeasureLevelCode)
                .map(MeasureLevelCode::getGateLevelName)
                .orElse(null);
        String toMeasureLevelName = Optional.ofNullable(raw.getToMeasureLevelCode())
                .flatMap(ApprovalListItemMapper::safeFromMeasureLevelCode)
                .map(MeasureLevelCode::getGateLevelName)
                .orElse(null);
        String nodeMeasureCurrentLevel = Optional.ofNullable(raw.getNodeMeasureCurrentLevelCode())
                .flatMap(ApprovalListItemMapper::safeFromMeasureLevelCode)
                .map(MeasureLevelCode::getGateLevelName)
                .orElse(raw.getNodeMeasureCurrentLevelCode());
        String nodeMeasureCurrentLevelCode = raw.getNodeMeasureCurrentLevelCode();

        User ownerUser = raw.getMeasureOwnerId() != null ? userMap.get(raw.getMeasureOwnerId()) : null;
        User approverUser = raw.getDisplayApproverUserId() != null ? userMap.get(raw.getDisplayApproverUserId()) : null;

        return ApprovalListItemDto.builder()
                .requestId(raw.getRequestId())
                .approvalId(raw.getApprovalId())
                .businessId(raw.getBusinessId())
                .measureId(raw.getMeasureId())
                .measureTrackingId(raw.getMeasureTrackingId())
                .measureName(raw.getMeasureName())
                .comment(raw.getComment())
                .approverComment(raw.getApproverComment())
                .departmentName(null)
                .measureDepartmentCode(raw.getMeasureDepartmentCode())
                .measureDepartmentName(null)
                .measureOwnerDepartment(ownerUser != null ? ownerUser.getDepartmentCode() : null)
                .measureOwnerId(raw.getMeasureOwnerId())
                .measureOwnerName(ownerUser != null ? ownerUser.getName() : null)
                .measureOwnerTitleCode(ownerUser != null ? ownerUser.getPositionCode() : null)
                .measureOwnerTitleName(null)
                .approvalTypeCode(raw.getApprovalTypeCode())
                .approvalTypeName(approvalTypeName)
                .fromMeasureLevelCode(raw.getFromMeasureLevelCode())
                .fromMeasureLevelName(fromMeasureLevelName)
                .toMeasureLevelCode(raw.getToMeasureLevelCode())
                .toMeasureLevelName(toMeasureLevelName)
                .nodeMeasureCurrentLevel(nodeMeasureCurrentLevel)
                .nodeMeasureCurrentLevelCode(nodeMeasureCurrentLevelCode)
                .approvalStatusCode(raw.getApprovalStatusCode())
                .approvalStatusName(approvalStatusName)
                .currentApproverId(raw.getDisplayApproverUserId())
                .currentApproverName(approverUser != null ? approverUser.getName() : null)
                .currentApproverTitleCode(approverUser != null ? approverUser.getPositionCode() : null)
                .currentApproverTitleName(null)
                .requestDate(raw.getRequestDate())
                .approverRequestedDate(raw.getApproverRequestedDate())
                .approvedDate(raw.getApprovedDate())
                .viewerRoleOnMeasure(raw.getViewerRoleOnMeasure())
                .currentApproverOrder(raw.getCurrentApproverOrder())
                .boardCoachId(raw.getBoardCoachId())
                .pmoId(raw.getPmoId())
                .moduleControllerId(raw.getModuleControllerId())
                .moduleLeaderId(raw.getModuleLeaderId())
                .isSecure(raw.getIsSecure())
                .build();
    }

    private static Optional<ComApprovalTypeCode> safeFromApprovalTypeCode(String code) {
        try {
            return Optional.of(ComApprovalTypeCode.fromCode(code));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private static Optional<ComApprovalStatusCode> safeFromApprovalStatusCode(String code) {
        try {
            return Optional.of(ComApprovalStatusCode.fromCode(code));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    private static Optional<MeasureLevelCode> safeFromMeasureLevelCode(String code) {
        try {
            return Optional.of(MeasureLevelCode.fromCode(code));
        } catch (Exception e) {
            return Optional.empty();
        }
    }
}
