package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSecurityUserRepository;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Measure 보안·열람 가능 여부의 단일 평가 로직. 조회/검증 서비스가 각각 DI로 사용한다.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MeasureSecurityAccessEvaluator {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureSecurityUserRepository measureSecurityUserRepository;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    /**
     * Measure 존재·사업 소속 검증 후, 보안 여부 및 (보안일 때만) viewer 열람 가능 여부를 계산한다.
     *
     * @param viewerUserId 현재 사용자 member_no (null이면 보안 Measure에 대해 열람 불가로 처리)
     */
    public MeasureSecurityAccessSnapshot evaluate(Long businessId, Long measureId, Long viewerUserId) {
        NodeMeasure measure = nodeMeasureQueryPort
                .findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND));
        if (!businessId.equals(measure.getNodeBusinessId())) {
            log.warn(
                    "MeasureSecurity access: business mismatch | measureId={} expectedBusinessId={} actual={}",
                    measureId,
                    businessId,
                    measure.getNodeBusinessId());
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        boolean secure = Boolean.TRUE.equals(measure.getIsSecure());
        boolean viewerHasReadPermission =
                resolveViewerHasReadPermission(measure, measureId, viewerUserId, secure, businessId);
        return new MeasureSecurityAccessSnapshot(secure, viewerHasReadPermission);
    }

    private boolean resolveViewerHasReadPermission(
            NodeMeasure measure, Long measureId, Long viewerUserId, boolean secure, Long businessId) {
        if (!secure) {
            return true;
        }
        if (viewerUserId == null) {
            return false;
        }
        if (userBusinessRoleResolver.isPmoOrAdmin(viewerUserId, businessId)) {
            return true;
        }
        return isStaffingMember(measure, viewerUserId)
                || measureSecurityUserRepository.existsByNodeMeasureIdAndReaderId(measureId, viewerUserId);
    }

    private static boolean isStaffingMember(NodeMeasure m, Long userId) {
        return userId != null
                && (Objects.equals(userId, m.getMeasureOwnerId())
                        || Objects.equals(userId, m.getPmoId())
                        || Objects.equals(userId, m.getModuleLeaderId())
                        || Objects.equals(userId, m.getModuleControllerId())
                        || Objects.equals(userId, m.getBoardCoachId()));
    }
}
