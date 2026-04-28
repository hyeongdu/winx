package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.NodeStaffingPolicyValidator;
import com.lge.winx.biz.biznodes.application.dto.NodeStaffingChangeDecision;
import com.lge.winx.biz.biznodes.application.dto.RequestedStaffing;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureStaffingUseCase;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.contextinfo.ContextInfoUtil;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class MeasureStaffingService implements MeasureStaffingUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final NodeMeasureCommandPort nodeMeasureCommandPort;
    private final NodeStaffingPolicyValidator nodeStaffingPolicyValidator;

    @Override
    public void updateStaffing(Long measureId, Long businessId, Boolean isAuthInheritanceDetached, Long pmoId, Long moduleLeaderId,
                               Long moduleControllerId, Long boardCoachId) {
        validateRequired(measureId, businessId, pmoId, moduleLeaderId, moduleControllerId, boardCoachId);
        nodeStaffingPolicyValidator.validateDetachedRequired(isAuthInheritanceDetached);

        String creatorId = ContextInfoUtil.getContextMemberNoToString();

        log.info("updateStaffing requesterId={}, measureId={}, businessId={}, isAuthInheritanceDetached={}, pmoId={}, moduleLeaderId={}, " +
                        "moduleControllerId={}, boardCoachId= {}",
                creatorId,
                measureId, businessId, isAuthInheritanceDetached, pmoId, moduleLeaderId, moduleControllerId, boardCoachId);

        var measure = nodeMeasureQueryPort.findById(measureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
        if (!Objects.equals(measure.getNodeBusinessId(), businessId)) {
            throw new CustomApiException(BaseErrorCode.NODE_UPDATE_BUSINESS_MISMATCH);
        }
        if (measure.getNodeInitiative() != null && Boolean.TRUE.equals(measure.getNodeInitiative().getIsTmp())) {
            throw new CustomApiException(BaseErrorCode.NODE_MOVE_TMP_NOT_ALLOWED);
        }

        RequestedStaffing requested = new RequestedStaffing(
                pmoId,
                moduleLeaderId,
                moduleControllerId,
                boardCoachId,
                null,
                isAuthInheritanceDetached
        );
        NodeStaffingChangeDecision decision = nodeStaffingPolicyValidator.prepareForUpdate(
                measure.getPmoId(),
                measure.getModuleLeaderId(),
                measure.getModuleControllerId(),
                measure.getBoardCoachId(),
                measure.getIsAuthInheritanceDetached(),
                requested,
                businessId
        );
        if (decision.isNoOp()) {
            return;
        }
        if (decision.staffingChanged()) {
            log.info(
                    "===> [MeasureStaffingService] Measure staffing changed by UPDATE. requesterId={}, measureId={}, businessId={}, detached={}, before=[pmo={}, leader={}, controller={}, coach={}], after=[pmo={}, leader={}, controller={}, coach={}]",
                    creatorId,
                    measureId,
                    businessId,
                    isAuthInheritanceDetached,
                    measure.getPmoId(), measure.getModuleLeaderId(), measure.getModuleControllerId(), measure.getBoardCoachId(),
                    pmoId, moduleLeaderId, moduleControllerId, boardCoachId);
        }

        nodeMeasureCommandPort.updateStaffing(
                measureId,
                isAuthInheritanceDetached,
                pmoId,
                moduleLeaderId,
                moduleControllerId,
                boardCoachId,
                creatorId
        );
    }

    private void validateRequired(Long measureId, Long businessId, Long pmoId, Long moduleLeaderId,
                                  Long moduleControllerId, Long boardCoachId) {
        if (measureId == null || businessId == null) {
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        if (pmoId == null || moduleLeaderId == null || moduleControllerId == null || boardCoachId == null) {
            throw new CustomApiException(BaseErrorCode.NODE_INVALID_STAFFING);
        }
    }
}
