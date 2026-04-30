package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.account.access.application.UserBusinessRoleResolver;
import com.lge.winx.account.user.enums.Role;
import com.lge.winx.biz.measure.nodemeasure.api.dto.SaveRealizationRequest;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureRealizationSaveUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class NodeMeasureRealizationSaveService implements NodeMeasureRealizationSaveUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final UserBusinessRoleResolver userBusinessRoleResolver;

    @Override
    public void saveRealization(SaveRealizationRequest request) {
        Long userId = ContextInfoUtil.getContextMemberNoToLong();

        log.info("[NodeMeasureRealizationSaveService] saveRealization - requester: {}, request: {}", userId, request);

        NodeMeasure measure = nodeMeasureQueryPort.findById(request.getNodeMeasureId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND,
                        "id: " + request.getNodeMeasureId()));

        if (!Boolean.TRUE.equals(measure.getIsActive())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_NOT_FOUND, "id: " + request.getNodeMeasureId());
        }

        if (!MeasureLevelCode.IL4.getCode().equals(measure.getMeasureLevelCode()) &&
                !MeasureLevelCode.IL3.getCode().equals(measure.getMeasureLevelCode())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_LEVEL_INVALID);
        }

        if (!ComMeasureStatusCode.START.getCode().equals(measure.getMeasureStatusCode())) {
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }

        Role role = userBusinessRoleResolver.findRole(userId, measure.getNodeBusinessId())
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED));

        if (!checkPermission(role, userId, measure)) {
            throw new CustomApiException(BaseErrorCode.MEASURE_EDIT_ACCESS_DENIED);
        }


        nodeMeasureCommandPort.updateRealizationComment(request.getNodeMeasureId(), request.getRealizationComment(), userId);
    }


    // IL3: Measure의 MeasureOwner, PMO, ADMIN 가능
    // IL4: PMO, ADMIN 가능
    private boolean checkPermission(Role role, Long userId, NodeMeasure measure) {
        if (role == Role.PMO || role == Role.ADMIN) {
            return true;
        }
        if (MeasureLevelCode.IL4.getCode().equals(measure.getMeasureLevelCode())) {
            return false;
        }
        return measure.getMeasureOwnerId() != null && userId.equals(measure.getMeasureOwnerId());
    }
}
