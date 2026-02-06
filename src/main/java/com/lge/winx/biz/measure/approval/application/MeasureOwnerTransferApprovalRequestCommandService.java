package com.lge.winx.biz.measure.approval.application;

import com.lge.winx.biz.measure.approval.api.dto.CreateMeasureOwnerTransferApprovalRequest;
import com.lge.winx.biz.measure.approval.application.port.MeasureOwnerTransferApprovalRequestUseCase;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.account.access.persistence.port.UserBusinessQueryPort;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 권한 이관 승인 요청 UseCase 구현.
 * Transfer 관련 조회·권한 검증은 여기서 수행하고, 공통 실행만 {@link MeasureApprovalRequestCommandService} 주입으로 사용.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MeasureOwnerTransferApprovalRequestCommandService implements MeasureOwnerTransferApprovalRequestUseCase {

    private final MeasureApprovalRequestCommandService requestCommandService;
    private final NodeMeasureQueryPort measureQueryPort;
    private final UserBusinessQueryPort userBusinessQueryPort;

    @Override
    public void execute(CreateMeasureOwnerTransferApprovalRequest request) {
        String requesterId = ContextInfoUtil.getContextUser().id();
        for (Long measureId : request.getMeasureIdList()) {
            NodeMeasure measure = measureQueryPort.findById(measureId)
                    .orElseThrow(() -> new CustomApiException(BaseErrorCode.APPROVAL_MEASURE_NOT_FOUND));
            validateMeasureOwnerTransferRequestPermission(measure);
            requestCommandService.executeMeasureOwnerTransferApprovalRequest(
                    measure, request.getToOwnerId(), request.getComment(), requesterId);
        }
    }

    /** Transfer 전용: IL0/IL4 불가, Measure Owner 또는 해당 사업 PMO·Admin만 요청 가능. */
    private void validateMeasureOwnerTransferRequestPermission(NodeMeasure measure) {
        String levelCode = measure.getMeasureLevelCode();
        if (MeasureLevelCode.IL0.getCode().equals(levelCode) || MeasureLevelCode.IL4.getCode().equals(levelCode)) {
            log.warn("권한 이관 승인 요청 불가: measure 레벨이 IL0 또는 IL4임 measureId={}, measureLevelCode={}", measure.getId(), levelCode);
            throw new CustomApiException(BaseErrorCode.APPROVAL_OWNER_TRANSFER_NOT_ALLOWED_FOR_LEVEL);
        }
        Long currentUserId = ContextInfoUtil.getContextMemberNoToLong();
        if (currentUserId != null && measure.getMeasureOwnerId() != null
                && currentUserId.equals(measure.getMeasureOwnerId())) {
            return;
        }
        if (currentUserId != null && measure.getNodeBusinessId() != null) {
            boolean isPmoOrAdminOfBusiness = userBusinessQueryPort.findRoleCode(currentUserId, measure.getNodeBusinessId())
                    .filter(roleCode -> Role.PMO.getCode().equals(roleCode) || Role.ADMIN.getCode().equals(roleCode))
                    .isPresent();
            if (isPmoOrAdminOfBusiness) {
                return;
            }
        }
        log.warn("권한 이관 승인 요청 권한 없음: userId={}, measureId={}, measureOwnerId={}, nodeBusinessId={}",
                currentUserId, measure.getId(), measure.getMeasureOwnerId(), measure.getNodeBusinessId());
        throw new CustomApiException(BaseErrorCode.APPROVAL_UNAUTHORIZED_REQUESTER);
    }
}
