package com.lge.winx.biz.measure.nodemeasure.application;

import com.lge.winx.biz.measure.nodemeasure.application.port.NodeMeasureValidationUseCase;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlan;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import com.lge.winx.biz.measure.shared.persistence.port.NodeMeasureQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureTaskQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialDetailQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanQueryPort;
import com.lge.winx.biz.measure.shared.persistence.port.MeasurePotentialPlanDetailQueryPort;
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
    private final MeasureTaskPlanQueryPort measureTaskPlanQueryPort;
    private final MeasureTaskQueryPort measureTaskQueryPort;
    private final MeasurePotentialQueryPort measurePotentialQueryPort;
    private final MeasurePotentialDetailQueryPort measurePotentialDetailQueryPort;
    private final MeasurePotentialPlanQueryPort measurePotentialPlanQueryPort;
    private final MeasurePotentialPlanDetailQueryPort measurePotentialPlanDetailQueryPort;

    @Override
    public NodeMeasure validateCompleteness(Long nodeMeasureId, String measureLevelCode) {
        NodeMeasure nodeMeasure = nodeMeasureQueryPort.findById(nodeMeasureId)
                .orElseThrow(() -> {
                    log.error("validation failed: reason=not_found nodeMeasureId={}", nodeMeasureId);
                    return new CustomApiException(BaseErrorCode.NODE_MEASURE_NOT_FOUND);
                });

        List<String> missingFields = new ArrayList<>();

        // Ensure requested level matches current measure level
        if (!StringUtils.hasText(nodeMeasure.getMeasureLevelCode())
                || !nodeMeasure.getMeasureLevelCode().equals(measureLevelCode)) {
            log.error("validation failed: reason=level_mismatch nodeMeasureId={} measureLevel={} requestLevel={}",
                    nodeMeasureId, nodeMeasure.getMeasureLevelCode(), measureLevelCode);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Measure level code mismatch");
        }

        if (MeasureLevelCode.IL0.getCode().equals(measureLevelCode)) {
            // Identification fields
            validateField(missingFields, "Measure Name", nodeMeasure.getName());
            validateField(missingFields, "Measure Type", nodeMeasure.getMeasureTypeCode());

            // Initiative hierarchy info
            if (nodeMeasure.getNodeInitiativeId() == null) {
                missingFields.add("Initiative (Hierarchy Info)");
            }

            // Organization / Status fields
            validateField(missingFields, "Legal Entity", nodeMeasure.getMeasureLegalEntityCode());
            validateField(missingFields, "Cost Center", nodeMeasure.getMeasureCostCenterCode());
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
        } else if (MeasureLevelCode.IL1.getCode().equals(measureLevelCode)) {
            // Plan - Section 1 fields (NodeMeasure table)
            if (nodeMeasure.getModuleLeaderId() == null) {
                missingFields.add("Module Leader");
            }
            validateField(missingFields, "Frequency", nodeMeasure.getMeasureFrequencyCode());
            validateField(missingFields, "Customized", nodeMeasure.getMeasureCustomizedCode());
            validateField(missingFields, "Measure Description", nodeMeasure.getDescription());
            if (nodeMeasure.getModuleControllerId() == null) {
                missingFields.add("Controller");
            }
            validateField(missingFields, "OH Account", nodeMeasure.getMeasureAccountCode());
            validateField(missingFields, "Assumption of Measure", nodeMeasure.getAssumptionOfMeasure());

            // Plan - Section 2 fields (measure_task_plan)
            List<MeasureTaskPlan> taskPlans = measureTaskPlanQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
            if (taskPlans.isEmpty()) {
                missingFields.add("Task Plan");
            } else {
                for (int i = 0; i < taskPlans.size(); i++) {
                    MeasureTaskPlan plan = taskPlans.get(i);
                    String row = String.valueOf(i + 1);
                    validateField(missingFields, "Task Plan Action Plan (row " + row + ")", plan.getAction());
                    validateField(missingFields, "Task Plan Remark (row " + row + ")", plan.getRemarks());
                    if (plan.getStartDate() == null) {
                        missingFields.add("Task Plan Start (row " + row + ")");
                    }
                    if (plan.getEndDate() == null) {
                        missingFields.add("Task Plan End (row " + row + ")");
                    }
                }
            }

            // Plan - Section 3 fields (measure_potential_plan /
            // measure_potential_plan_detail)
            List<MeasurePotentialPlan> potentialPlans = measurePotentialPlanQueryPort
                    .findActiveByNodeMeasureId(nodeMeasureId);
            if (potentialPlans.isEmpty()) {
                missingFields.add("Potential Plan");
            } else {
                for (int i = 0; i < potentialPlans.size(); i++) {
                    MeasurePotentialPlan plan = potentialPlans.get(i);
                    String row = String.valueOf(i + 1);
                    validateField(missingFields, "Potential Plan Account (row " + row + ")", plan.getMeasureAccountCode());

                    if (plan.getId() == null) {
                        missingFields.add("Potential Plan Detail (row " + row + ")");
                        continue;
                    }

                    List<MeasurePotentialPlanDetail> details = measurePotentialPlanDetailQueryPort
                            .findByMeasurePotentialPlanId(plan.getId());
                    if (details.isEmpty()) {
                        missingFields.add("Potential Plan Detail (row " + row + ")");
                    } else {
                        for (int j = 0; j < details.size(); j++) {
                            MeasurePotentialPlanDetail detail = details.get(j);
                            String detailRow = row + "." + (j + 1);
                            if (detail.getYear() == null) {
                                missingFields.add("Potential Plan Year (row " + detailRow + ")");
                            }
                            if (detail.getAmountJan() == null) {
                                missingFields.add("Potential Plan Jan (row " + detailRow + ")");
                            }
                            if (detail.getAmountFeb() == null) {
                                missingFields.add("Potential Plan Feb (row " + detailRow + ")");
                            }
                            if (detail.getAmountMar() == null) {
                                missingFields.add("Potential Plan Mar (row " + detailRow + ")");
                            }
                            if (detail.getAmountApr() == null) {
                                missingFields.add("Potential Plan Apr (row " + detailRow + ")");
                            }
                            if (detail.getAmountMay() == null) {
                                missingFields.add("Potential Plan May (row " + detailRow + ")");
                            }
                            if (detail.getAmountJun() == null) {
                                missingFields.add("Potential Plan Jun (row " + detailRow + ")");
                            }
                            if (detail.getAmountJul() == null) {
                                missingFields.add("Potential Plan Jul (row " + detailRow + ")");
                            }
                            if (detail.getAmountAug() == null) {
                                missingFields.add("Potential Plan Aug (row " + detailRow + ")");
                            }
                            if (detail.getAmountSep() == null) {
                                missingFields.add("Potential Plan Sep (row " + detailRow + ")");
                            }
                            if (detail.getAmountOct() == null) {
                                missingFields.add("Potential Plan Oct (row " + detailRow + ")");
                            }
                            if (detail.getAmountNov() == null) {
                                missingFields.add("Potential Plan Nov (row " + detailRow + ")");
                            }
                            if (detail.getAmountDec() == null) {
                                missingFields.add("Potential Plan Dec (row " + detailRow + ")");
                            }
                        }
                    }
                }
            }
        } else if (MeasureLevelCode.IL2.getCode().equals(measureLevelCode)) {
            // Implementation - Section 1 fields (measure_task)
            List<MeasureTask> tasks = measureTaskQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
            if (tasks.isEmpty()) {
                missingFields.add("Task");
            } else {
                for (int i = 0; i < tasks.size(); i++) {
                    MeasureTask task = tasks.get(i);
                    String row = String.valueOf(i + 1);
                    validateField(missingFields, "Task Action (row " + row + ")", task.getAction());
                    validateField(missingFields, "Task Remark (row " + row + ")", task.getRemarks());
                    if (task.getStartDate() == null) {
                        missingFields.add("Task Start (row " + row + ")");
                    }
                    if (task.getEndDate() == null) {
                        missingFields.add("Task End (row " + row + ")");
                    }
                }
            }

            // Implementation - Section 2 fields (measure_potential /
            // measure_potential_detail)
            List<MeasurePotential> potentials = measurePotentialQueryPort.findActiveByNodeMeasureId(nodeMeasureId);
            if (potentials.isEmpty()) {
                missingFields.add("Potential");
            } else {
                for (int i = 0; i < potentials.size(); i++) {
                    MeasurePotential potential = potentials.get(i);
                    String row = String.valueOf(i + 1);
                    validateField(missingFields, "Potential Account (row " + row + ")", potential.getMeasureAccountCode());

                    if (potential.getId() == null) {
                        missingFields.add("Potential Detail (row " + row + ")");
                        continue;
                    }

                    List<MeasurePotentialDetail> details = measurePotentialDetailQueryPort
                            .findByMeasurePotentialId(potential.getId());
                    if (details.isEmpty()) {
                        missingFields.add("Potential Detail (row " + row + ")");
                    } else {
                        for (int j = 0; j < details.size(); j++) {
                            MeasurePotentialDetail detail = details.get(j);
                            String detailRow = row + "." + (j + 1);
                            if (detail.getYear() == null) {
                                missingFields.add("Potential Year (row " + detailRow + ")");
                            }
                            if (detail.getAmountJan() == null) {
                                missingFields.add("Potential Jan (row " + detailRow + ")");
                            }
                            if (detail.getAmountFeb() == null) {
                                missingFields.add("Potential Feb (row " + detailRow + ")");
                            }
                            if (detail.getAmountMar() == null) {
                                missingFields.add("Potential Mar (row " + detailRow + ")");
                            }
                            if (detail.getAmountApr() == null) {
                                missingFields.add("Potential Apr (row " + detailRow + ")");
                            }
                            if (detail.getAmountMay() == null) {
                                missingFields.add("Potential May (row " + detailRow + ")");
                            }
                            if (detail.getAmountJun() == null) {
                                missingFields.add("Potential Jun (row " + detailRow + ")");
                            }
                            if (detail.getAmountJul() == null) {
                                missingFields.add("Potential Jul (row " + detailRow + ")");
                            }
                            if (detail.getAmountAug() == null) {
                                missingFields.add("Potential Aug (row " + detailRow + ")");
                            }
                            if (detail.getAmountSep() == null) {
                                missingFields.add("Potential Sep (row " + detailRow + ")");
                            }
                            if (detail.getAmountOct() == null) {
                                missingFields.add("Potential Oct (row " + detailRow + ")");
                            }
                            if (detail.getAmountNov() == null) {
                                missingFields.add("Potential Nov (row " + detailRow + ")");
                            }
                            if (detail.getAmountDec() == null) {
                                missingFields.add("Potential Dec (row " + detailRow + ")");
                            }
                        }
                    }
                }
            }
        } else if (MeasureLevelCode.IL3.getCode().equals(measureLevelCode)) {
            return nodeMeasure;
        } else {
            log.error("validation failed: reason=invalid_level nodeMeasureId={} level={}", nodeMeasureId,
                    measureLevelCode);
            throw new CustomApiException(BaseErrorCode.INVALID_REQUEST, "Unknown measure level code");
        }
        if (!missingFields.isEmpty()) {
            String message = "Missing required fields: " + String.join(", ", missingFields);
            log.error("validation failed: reason=missing_fields nodeMeasureId={} fields={}", nodeMeasureId,
                    missingFields);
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
