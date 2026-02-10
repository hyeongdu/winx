package com.lge.winx.biz.measure.task.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskPlan;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureTaskPlanRepository;
import com.lge.winx.biz.measure.task.application.dto.TaskPlanSaveCommand;
import com.lge.winx.biz.measure.task.application.port.MeasureTaskPlanCommandPort;
import com.lge.winx.shared.AppClock;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class MeasureTaskPlanCommandAdapter implements MeasureTaskPlanCommandPort {

    private static final Boolean ACTIVE = true;

    private final MeasureTaskPlanRepository measureTaskPlanRepository;

    @Override
    public boolean hasAnyByNodeMeasureId(Long nodeMeasureId) {
        return measureTaskPlanRepository.existsByNodeMeasureId(nodeMeasureId);
    }

    @Override
    @Transactional
    public void insertAll(Long nodeMeasureId, List<TaskPlanSaveCommand> list, String regId) {
        if (list == null || list.isEmpty()) {
            return;
        }
        for (TaskPlanSaveCommand cmd : list) {
            MeasureTaskPlan entity = toNewEntity(nodeMeasureId, cmd, regId);
            measureTaskPlanRepository.save(entity);
        }
    }

    @Override
    @Transactional
    public void deletePlan(Long planId) {
        measureTaskPlanRepository.findById(planId).ifPresent(measureTaskPlanRepository::delete);
    }

    @Override
    @Transactional
    public void updatePlan(Long planId, TaskPlanSaveCommand cmd, String regId) {
        Optional<MeasureTaskPlan> existing = measureTaskPlanRepository.findById(planId);
        if (existing.isEmpty()) {
            return;
        }
        MeasureTaskPlan entity = existing.get();
        updateEntity(entity, cmd, regId);
        entity.setIsActive(ACTIVE);
        measureTaskPlanRepository.save(entity);
    }

    @Override
    @Transactional
    public void insertPlan(Long nodeMeasureId, TaskPlanSaveCommand cmd, String regId) {
        MeasureTaskPlan entity = toNewEntity(nodeMeasureId, cmd, regId);
        measureTaskPlanRepository.save(entity);
    }

    private void updateEntity(MeasureTaskPlan entity, TaskPlanSaveCommand cmd, String updId) {
        entity.setAction(cmd.getName());
        entity.setTaskStatusCode(cmd.getTaskStatusCode());
        entity.setStartDate(cmd.getStartDate());
        entity.setEndDate(cmd.getEndDate());
        entity.setRemarks(cmd.getComment());
        entity.setTrackingId(cmd.getTrackingId());
        entity.setUpdId(updId);
        entity.setUpdDtm(AppClock.nowDateTime());
    }

    private MeasureTaskPlan toNewEntity(Long nodeMeasureId, TaskPlanSaveCommand cmd, String regId) {
        MeasureTaskPlan entity = new MeasureTaskPlan();
        entity.setNodeMeasureId(nodeMeasureId);
        entity.setAction(cmd.getName());
        entity.setTaskStatusCode(cmd.getTaskStatusCode());
        entity.setStartDate(cmd.getStartDate());
        entity.setEndDate(cmd.getEndDate());
        entity.setRemarks(cmd.getComment());
        entity.setTrackingId(cmd.getTrackingId());
        entity.setIsActive(ACTIVE);
        entity.setRegId(regId);
        entity.setRegDtm(AppClock.nowDateTime());
        return entity;
    }
}
