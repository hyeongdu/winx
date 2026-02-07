package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.biznodes.application.dto.InitiativeContextDto;
import com.lge.winx.biz.biznodes.application.port.shared.TempInitiativeContextQueryUseCase;
import com.lge.winx.biz.measure.nodemeasure.application.port.MeasureLevelValidationUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MeasureLevelValidationService implements MeasureLevelValidationUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final TempInitiativeContextQueryUseCase tempInitiativeContextQueryUseCase;

    @Override
    public NodeMeasure validate(Long businessId, Long nodeMeasureId, MeasureLevelCode targetLevel) {

        if (businessId == null || nodeMeasureId == null || targetLevel == null) {
            log.warn("Measure level validation failed: businessId={}, measureId={}, targetLevel={}",
                    businessId, nodeMeasureId, targetLevel);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        log.info("Measure level validation request: businessId={}, measureId={}, targetLevel={}",
                businessId, nodeMeasureId, targetLevel);

        return switch (targetLevel) {
            case IL1 -> validateForIl1(businessId, nodeMeasureId);
            case IL2 -> validateForIl2(businessId, nodeMeasureId);
            case IL3 -> validateForIl3(businessId, nodeMeasureId);
            case IL4 -> validateForIl4(businessId, nodeMeasureId);
            default -> {
                log.info("Unsupported measure level: {}", targetLevel);
                throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
            }
        };
    }

    private NodeMeasure validateForIl1(Long businessId, Long nodeMeasureId) {
        NodeMeasure measure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> {
                    log.warn("Measure not found for IL1 validation: businessId={}, measureId={}",
                            businessId, nodeMeasureId);
                    return new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND);
                });

        //tmp에 있는지 확인
        InitiativeContextDto tempContext = tempInitiativeContextQueryUseCase.getTempContext(businessId);
        validateNotNull(tempContext);
        if (tempContext.getInitiativeId().equals(measure.getNodeInitiativeId())) {
            log.warn("Invalid temp context for IL1 validation: businessId={}, measureId={}, initiativeId={}",
                    businessId, nodeMeasureId, measure.getNodeInitiativeId());
            throw new CustomApiException(BaseErrorCode.MEASURE_STATUS_INVALID);
        }

        // Measure Leve IL0인지 확인
        if (!MeasureLevelCode.IL0.getCode().equals(measure.getMeasureLevelCode())) {
            log.warn("Measure level mismatch for IL1 validation: businessId={}, measureId={}, levelCode={}",
                    businessId, nodeMeasureId, measure.getMeasureLevelCode());
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }

        //moduleControllerId, boardCoachId, moduleLeaderId, pmoId, measureOwnerId 확인
        // Measure Name, Measure Type, Legal Entity, Cost Center, Period != null 확인
        validateNotBlank(measure.getName());
        validateNotBlank(measure.getMeasureTypeCode());
        validateNotBlank(measure.getMeasureLegalEntityCode());
        validateNotBlank(measure.getMeasureCostCenterCode());
        validateNotNull(measure.getMeasureOwnerId());
        validateNotNull(measure.getPmoId());
        validateNotNull(measure.getModuleLeaderId());
        validateNotNull(measure.getModuleControllerId());
        validateNotNull(measure.getBoardCoachId());
        validateNotNull(measure.getStartYear());
        validateNotNull(measure.getEndYear());

        // Status-Started 확인
        if (!ComMeasureStatusCode.START.getCode().equals(measure.getMeasureStatusCode())) {
            log.warn("Measure status mismatch for IL1 validation: businessId={}, measureId={}, statusCode={}",
                    businessId, nodeMeasureId, measure.getMeasureStatusCode());
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
        return measure;
    }

    private NodeMeasure validateForIl2(Long businessId, Long nodeMeasureId) {
        // TODO: add validation for IL2
        return nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
    }

    private NodeMeasure validateForIl3(Long businessId, Long nodeMeasureId) {
        // TODO: add validation for IL3
        return nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
    }

    private NodeMeasure validateForIl4(Long businessId, Long nodeMeasureId) {
        // TODO: add validation for IL4
        return nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND));
    }

    private void validateNotNull(Object value) {
        if (value == null) {
            log.warn("Validation failed: required value is null");
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }

    private void validateNotBlank(String value) {
        if (value == null || value.isBlank()) {
            log.warn("Validation failed: required string is blank");
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST);
        }
    }
}
