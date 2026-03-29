package com.lge.winx.biz.measure.nodemeasure.application.component;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Task 저장 전·후 스냅샷은 동일 영속 엔티티를 가리키면 갱신 후 값이 섞이므로, 비교용으로 얕은 복사본을 담는다.
 * <p>노드 측정 저장, Mass Upload, task 구현 반영 등 서로 다른 진입점에서 동일 규칙으로 공유한다.</p>
 */
public final class MeasureTaskSnapshotUtil {

    private MeasureTaskSnapshotUtil() {}

    public static Map<Integer, MeasureTask> mapByTrackingId(List<MeasureTask> tasks) {
        Map<Integer, MeasureTask> map = new LinkedHashMap<>();
        if (tasks == null) {
            return map;
        }
        for (MeasureTask t : tasks) {
            if (t != null && t.getTrackingId() != null) {
                map.put(t.getTrackingId(), shallowCopy(t));
            }
        }
        return map;
    }

    public static MeasureTask shallowCopy(MeasureTask t) {
        if (t == null) {
            return null;
        }
        MeasureTask c = new MeasureTask();
        c.setId(t.getId());
        c.setNodeMeasureId(t.getNodeMeasureId());
        c.setAction(t.getAction());
        c.setTaskStatusCode(t.getTaskStatusCode());
        c.setPlanStartDate(t.getPlanStartDate());
        c.setPlanEndDate(t.getPlanEndDate());
        c.setStartDate(t.getStartDate());
        c.setEndDate(t.getEndDate());
        c.setDiffEndDay(t.getDiffEndDay());
        c.setRemarks(t.getRemarks());
        c.setTrackingId(t.getTrackingId());
        c.setIsActive(t.getIsActive());
        c.setRegId(t.getRegId());
        c.setRegDtm(t.getRegDtm());
        c.setUpdId(t.getUpdId());
        c.setUpdDtm(t.getUpdDtm());
        return c;
    }
}
