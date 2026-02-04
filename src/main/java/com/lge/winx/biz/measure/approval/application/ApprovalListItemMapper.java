package com.lge.winx.biz.measure.approval.application;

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
    public static ApprovalListItemDto toDto(ApprovalListRawItem raw, Map<Long, User> userMap) {
        String approvalTypeName = Optional.ofNullable(raw.getApprovalTypeCode())
                .flatMap(ApprovalListItemMapper::safeFromApprovalTypeCode)
                .map(ComApprovalTypeCode::getName)
                .orElse(raw.getApprovalTypeCode());
        String approvalStatusName = Optional.ofNullable(raw.getApprovalStatusCode())
                .flatMap(ApprovalListItemMapper::safeFromApprovalStatusCode)
                .map(ComApprovalStatusCode::getName)
                .orElse(raw.getApprovalStatusCode());
        String requestLevelDisplay = buildRequestLevelDisplay(raw.getFromMeasureLevelCode(), raw.getToMeasureLevelCode());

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
                .measureOwnerDepartment(ownerUser != null ? ownerUser.getDepartmentCode() : null)
                .measureOwnerId(raw.getMeasureOwnerId())
                .measureOwnerName(ownerUser != null ? ownerUser.getName() : null)
                .measureOwnerTitle(ownerUser != null ? ownerUser.getPositionCode() : null)
                .approvalTypeCode(raw.getApprovalTypeCode())
                .approvalTypeName(approvalTypeName)
                .requestLevelDisplay(requestLevelDisplay)
                .approvalStatusCode(raw.getApprovalStatusCode())
                .approvalStatusName(approvalStatusName)
                .currentApproverId(raw.getDisplayApproverUserId())
                .currentApproverName(approverUser != null ? approverUser.getName() : null)
                .currentApproverTitle(approverUser != null ? approverUser.getPositionCode() : null)
                .requestDate(raw.getRequestDate())
                .approvedDate(raw.getApprovedDate())
                .build();
    }

    private static String buildRequestLevelDisplay(String fromCode, String toCode) {
        if (fromCode == null && toCode == null) {
            return null;
        }
        String from = Optional.ofNullable(fromCode)
                .flatMap(ApprovalListItemMapper::safeFromMeasureLevelCode)
                .map(MeasureLevelCode::getGateLevelName)
                .orElse(fromCode);
        String to = Optional.ofNullable(toCode)
                .flatMap(ApprovalListItemMapper::safeFromMeasureLevelCode)
                .map(MeasureLevelCode::getGateLevelName)
                .orElse(toCode);
        return (from != null ? from : "") + "→" + (to != null ? to : "");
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
