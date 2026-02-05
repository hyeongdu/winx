package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureValidationUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeMeasureValidationService implements NodeMeasureValidationUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;

    @Override
    public NodeMeasure validateCompleteness(Long nodeMeasureId, String measureLevelCode) {
        NodeMeasure nodeMeasure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> {
                    log.error("validation failed: reason=not_found nodeMeasureId={}", nodeMeasureId);
                    return new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND);
                });

        if (!MeasureLevelCode.IDENTIFICATION.getCode().equals(measureLevelCode)) {
            return nodeMeasure;
        }

        List<String> missingFields = new ArrayList<>();

        // Identification 정보
        validateField(missingFields, "Measure Name", nodeMeasure.getName());
        validateField(missingFields, "Measure Type", nodeMeasure.getMeasureTypeCode());

        // Initiative가 연결되어 있으면 Module, Workstream, Project 등 상위 계층 정보는 존재하는 것으로 간주
        if (nodeMeasure.getNodeInitiativeId() == null) {
            missingFields.add("Initiative (Hierarchy Info)");
        }

        // 조직/상태 정보
        validateField(missingFields, "Legal Entity", nodeMeasure.getMeasureLegalEntityCode());
        validateField(missingFields, "Cost Center", nodeMeasure.getMeasureCostCenterCode());
        validateField(missingFields, "Status", nodeMeasure.getMeasureStatusCode());

        if (nodeMeasure.getMeasureOwnerId() == null) {
            missingFields.add("Measure Owner");
        }

        if (nodeMeasure.getStartYear() == null || nodeMeasure.getEndYear() == null) {
            missingFields.add("Period (Start/End Year)");
        }

        if (!missingFields.isEmpty()) {
            String message = "Missing required fields: " + String.join(", ", missingFields);
            log.error("validation failed: reason=missing_fields nodeMeasureId={} fields={}", nodeMeasureId, missingFields);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, message);
        }

        return nodeMeasure;
    }

    private void validateField(List<String> missingFields, String fieldName, String value) {
        if (!StringUtils.hasText(value)) {
            missingFields.add(fieldName);
        }
    }
}
