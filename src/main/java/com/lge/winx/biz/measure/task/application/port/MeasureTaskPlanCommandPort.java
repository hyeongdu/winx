package com.lge.winx.biz.measure.task.application.port;

import com.lge.winx.biz.measure.task.application.dto.TaskPlanSaveCommand;
import java.util.List;

public interface MeasureTaskPlanCommandPort {

    /**
     * 해당 measure에 task plan이 하나라도 존재하는지 여부.
     */
    boolean hasAnyByNodeMeasureId(Long nodeMeasureId);

    /**
     * 최초등록: 해당 measure에 task plan만 insert(기존 건 삭제/갱신 없음).
     */
    void insertAll(Long nodeMeasureId, List<TaskPlanSaveCommand> list, String regId);

    /**
     * plan 한 건 삭제.
     */
    void deletePlan(Long planId);

    /**
     * plan 한 건 수정(필드 갱신).
     */
    void updatePlan(Long planId, TaskPlanSaveCommand cmd, String regId);

    /**
     * plan 한 건 insert.
     */
    void insertPlan(Long nodeMeasureId, TaskPlanSaveCommand cmd, String regId);
}
