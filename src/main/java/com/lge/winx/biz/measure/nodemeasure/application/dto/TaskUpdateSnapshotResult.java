package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import java.util.Map;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TaskUpdateSnapshotResult {
    private final Long measureId;
    private final Map<Integer, MeasureTask> oldTaskByTrackingId;
    private final Map<Integer, MeasureTask> newTaskByTrackingId;
}

