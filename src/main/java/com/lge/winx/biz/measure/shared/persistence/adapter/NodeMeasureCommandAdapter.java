package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureCreateCommand;
import com.lge.winx.biz.measure.nodemeasure.application.dto.NodeMeasureTemporarySaveCommand;
import com.lge.winx.biz.measure.shared.persistence.mapper.NodeMeasureMapper;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureCommandPort;
import com.lge.winx.biz.measure.shared.persistence.repository.NodeMeasureRepository;
import com.lge.winx.shared.AppClock;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class NodeMeasureCommandAdapter implements NodeMeasureCommandPort {

    private final NodeMeasureRepository nodeMeasureRepository;
    private final NodeMeasureMapper nodeMeasureMapper;

    @Override
    public Long save(NodeMeasureCreateCommand command, String regId) {
        return nodeMeasureRepository.save(nodeMeasureMapper.toEntity(command, regId)).getId();
    }

    @Override
    public void updateTemporaryForIL0(Long measureId, NodeMeasureTemporarySaveCommand command, String updId) {
        nodeMeasureRepository.updateTemporary(
                measureId,
                command.getInitiativeId(),
                command.getName(),
                command.getLegalEntityCode(),
                command.getCostCenterCode(),
                command.getDepartmentCode(),
                command.getMeasureOwnerId(),
                command.getPmoId(),
                command.getModuleLeaderId(),
                command.getModuleControllerId(),
                command.getBoardCoachId(),
                command.getStartYear(),
                command.getEndYear(),
                command.getMeasureTypeCode(),
                command.getCurrencyCode() != null ? command.getCurrencyCode() : "KRW",
                updId,
                AppClock.nowDateTime()
        );
    }

    @Override
    public void updateTemporaryForIL1(Long measureId, String measureCustomizedCode, String measureFrequencyCode, String measureAccountCode, String description, String assumptionOfMeasure, String currencyCode, String updId) {
        nodeMeasureRepository.updateTemporaryIL1(
                measureId,
                measureCustomizedCode,
                measureFrequencyCode,
                measureAccountCode,
                description,
                assumptionOfMeasure,
                currencyCode,
                updId,
                AppClock.nowDateTime()
        );
    }

    @Override
    public void updateForIL2(Long businessId,
                             Long measureId,
                             String measureCustomizedCode,
                             String measureFrequencyCode,
                             String description,
                             String assumptionOfMeasure,
                             String updId) {
        nodeMeasureRepository.updateForIL2(
                businessId,
                measureId,
                measureCustomizedCode,
                measureFrequencyCode,
                description,
                assumptionOfMeasure,
                updId,
                AppClock.nowDateTime()
        );
    }

    @Override
    public void updateName(Long measureId, String name, String updId) {
        nodeMeasureRepository.updateName(measureId, name, updId, AppClock.nowDateTime());
    }

    @Override
    public void updateMeasureOwnerId(Long nodeMeasureId, Long measureOwnerId, String updId) {
        nodeMeasureRepository.updateMeasureOwnerId(nodeMeasureId, measureOwnerId, updId, AppClock.nowDateTime());
    }

    @Override
    public void updateStaffing(Long measureId,
                               Boolean isAuthInheritanceDetached,
                               Long pmoId,
                               Long moduleLeaderId,
                               Long moduleControllerId,
                               Long boardCoachId,
                               String updId) {
        nodeMeasureRepository.updateStaffing(
                measureId,
                isAuthInheritanceDetached,
                pmoId,
                moduleLeaderId,
                moduleControllerId,
                boardCoachId,
                updId,
                AppClock.nowDateTime()
        );
    }

    @Override
    public void updateIsActive(Long businessId, Long measureId, boolean isActive, String updId) {
        nodeMeasureRepository.updateIsActive(
                businessId,
                measureId,
                isActive,
                updId,
                AppClock.nowDateTime()
        );
    }

    @Override
    public void updateIsSecure(Long businessId, Long measureId, boolean isSecure, String updId) {
        int updated = nodeMeasureRepository.updateIsSecure(
                businessId, measureId, isSecure, updId, AppClock.nowDateTime());
        if (updated != 1) {
            throw new CustomApiException(
                    BaseErrorCode.MEASURE_NOT_FOUND,
                    "Measure not found or business mismatch: measureId=" + measureId + ", businessId=" + businessId);
        }
    }

    @Override
    public void updateRealizationComment(Long measureId, String realizationComment, Long updId) {
        nodeMeasureRepository.updateRealizationComment(measureId, realizationComment, String.valueOf(updId), AppClock.nowDateTime());
    }
}
