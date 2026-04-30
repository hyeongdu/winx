package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.component.NodeMeasureTemporarySaveLookupActiveValidator;
import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureValidationUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.code.BaseErrorCode;
import com.lge.winx.shared.exception.CustomApiException;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NodeMeasureValidationService implements NodeMeasureValidationUseCase {

    private final NodeMeasureQueryPort nodeMeasureQueryPort;
    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final NodeMeasureTemporarySaveLookupActiveValidator nodeMeasureTemporarySaveLookupActiveValidator;

    @Override
    public NodeMeasure validateCompleteness(Long nodeMeasureId, String measureLevelCode) {
        NodeMeasure nodeMeasure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> {
                    log.error("validation failed: reason=not_found nodeMeasureId={}", nodeMeasureId);
                    return new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND);
                });

        if (!StringUtils.hasText(nodeMeasure.getMeasureLevelCode())
                || !nodeMeasure.getMeasureLevelCode().equals(measureLevelCode)) {
            log.error("validation failed: reason=level_mismatch nodeMeasureId={} measureLevel={} requestLevel={}",
                    nodeMeasureId, nodeMeasure.getMeasureLevelCode(), measureLevelCode);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Measure level code mismatch");
        }

        MeasureLevelCode level;
        try {
            level = MeasureLevelCode.fromCode(measureLevelCode);
        } catch (IllegalArgumentException ex) {
            log.error("validation failed: reason=invalid_level nodeMeasureId={} level={}", nodeMeasureId,
                    measureLevelCode);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Unknown measure level code");
        }

        switch (level) {
            case IL0 -> validateIl0(nodeMeasureId, nodeMeasure);
            case IL1 -> validateIl1(nodeMeasureId, nodeMeasure);
            case IL2 -> validateIl2(nodeMeasureId, nodeMeasure);
            case IL3, IL4 -> {
                return nodeMeasure;
            }
        }

        return nodeMeasure;
    }

    private void validateIl0(Long nodeMeasureId, NodeMeasure nodeMeasure) {
        List<String> missingFields = new ArrayList<>();

        validateField(missingFields, "Measure Name", nodeMeasure.getName());
        validateField(missingFields, "Measure Type", nodeMeasure.getMeasureTypeCode());

        if (nodeMeasure.getNodeInitiativeId() == null) {
            missingFields.add("Initiative (Hierarchy Info)");
        }

        validateField(missingFields, "Legal Entity", nodeMeasure.getMeasureLegalEntityCode());
        validateField(missingFields, "Department", nodeMeasure.getDepartmentCode());
        validateField(missingFields, "Status", nodeMeasure.getMeasureStatusCode());

        if (nodeMeasure.getMeasureOwnerId() == null) {
            missingFields.add("Measure Owner");
        }
        if (nodeMeasure.getPmoId() == null) {
            missingFields.add("PMO");
        }
        if (nodeMeasure.getModuleLeaderId() == null) {
            missingFields.add("Module Leader");
        }
        if (nodeMeasure.getModuleControllerId() == null) {
            missingFields.add("Controller");
        }
        if (nodeMeasure.getBoardCoachId() == null) {
            missingFields.add("Board Coach");
        }
        if (nodeMeasure.getStartYear() == null || nodeMeasure.getEndYear() == null) {
            missingFields.add("Period (Start/End Year)");
        }

        throwIfMissingFields(nodeMeasureId, missingFields);
        nodeMeasureTemporarySaveLookupActiveValidator.validateActiveLookupCodesForCompletenessIl0(
                nodeMeasure.getNodeBusinessId(),
                nodeMeasure);
    }

    private void validateIl1(Long nodeMeasureId, NodeMeasure nodeMeasure) {
        List<String> missingFields = new ArrayList<>();

        if (nodeMeasure.getModuleLeaderId() == null) {
            missingFields.add("Module Leader");
        }
        validateField(missingFields, "Frequency", nodeMeasure.getMeasureFrequencyCode());
        validateField(missingFields, "Customized", nodeMeasure.getMeasureCustomizedCode());
        if (nodeMeasure.getModuleControllerId() == null) {
            missingFields.add("Controller");
        }
        validateField(missingFields, "OH Account", nodeMeasure.getMeasureAccountCode());
        validateField(missingFields, "Assumption of Measure", nodeMeasure.getAssumptionOfMeasure());

        List<MeasureTaskPlan> taskPlans = measureTaskPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        if (taskPlans.isEmpty()) {
            missingFields.add("Task Plan");
        } else {
            for (int i = 0; i < taskPlans.size(); i++) {
                MeasureTaskPlan plan = taskPlans.get(i);
                String row = String.valueOf(i + 1);
                validateField(missingFields, "Task Plan Action Plan (row " + row + ")", plan.getAction());
                if (plan.getStartDate() == null) {
                    missingFields.add("Task Plan Start (row " + row + ")");
                }
                if (plan.getEndDate() == null) {
                    missingFields.add("Task Plan End (row " + row + ")");
                }
            }
        }

        List<MeasurePotentialPlan> potentialPlans = measurePotentialPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        if (potentialPlans.isEmpty()) {
            missingFields.add("Potential Plan");
        } else {
            for (int i = 0; i < potentialPlans.size(); i++) {
                MeasurePotentialPlan plan = potentialPlans.get(i);
                String row = String.valueOf(i + 1);
                validateField(missingFields, "Potential Plan Account (row " + row + ")",
                        plan.getMeasureAccountCode());

                if (plan.getId() == null) {
                    missingFields.add("Potential Plan Detail (row " + row + ")");
                }
            }
        }

        throwIfMissingFields(nodeMeasureId, missingFields);

        nodeMeasureTemporarySaveLookupActiveValidator.validateActiveLookupCodesForCompletenessIl1(
                nodeMeasure.getNodeBusinessId(),
                nodeMeasure,
                potentialPlans);
    }

    private void validateIl2(Long nodeMeasureId, NodeMeasure nodeMeasure) {
        List<String> missingFields = new ArrayList<>();

        List<MeasureTask> tasks = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        if (tasks.isEmpty()) {
            missingFields.add("Task");
        } else {
            for (int i = 0; i < tasks.size(); i++) {
                MeasureTask task = tasks.get(i);
                String row = String.valueOf(i + 1);
                validateField(missingFields, "Task Action (row " + row + ")", task.getAction());
                if (task.getStartDate() == null) {
                    missingFields.add("Task Start (row " + row + ")");
                }
                if (task.getEndDate() == null) {
                    missingFields.add("Task End (row " + row + ")");
                }
            }
        }

        List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
        if (potentials.isEmpty()) {
            missingFields.add("Potential");
        } else {
            for (int i = 0; i < potentials.size(); i++) {
                MeasurePotential potential = potentials.get(i);
                String row = String.valueOf(i + 1);
                validateField(missingFields, "Potential Account (row " + row + ")",
                        potential.getMeasureAccountCode());

                if (potential.getId() == null) {
                    missingFields.add("Potential Detail (row " + row + ")");
                }
            }
        }

        throwIfMissingFields(nodeMeasureId, missingFields);

        nodeMeasureTemporarySaveLookupActiveValidator.validateActiveLookupCodesForCompletenessIl2(
                nodeMeasure.getNodeBusinessId(),
                potentials);
    }

    private void throwIfMissingFields(Long nodeMeasureId, List<String> missingFields) {
        if (missingFields.isEmpty()) {
            return;
        }
        String message = "Missing required fields: " + String.join(", ", missingFields);
        log.error("validation failed: reason=missing_fields nodeMeasureId={} fields={}", nodeMeasureId,
                missingFields);
        throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, message);
    }

    private void validateField(List<String> missingFields, String fieldName, String value) {
        if (!StringUtils.hasText(value)) {
            missingFields.add(fieldName);
        }
    }
}
