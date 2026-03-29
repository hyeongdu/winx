package com.lge.winx.biz.measure.nodemeasure.application.dto;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTask;
import java.util.Map;
import java.util.Objects;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class TaskUpdateSnapshotResult {
    private final Long measureId;
    private final Map<Integer, MeasureTask> oldTaskByTrackingId;
    private final Map<Integer, MeasureTask> newTaskByTrackingId;

    /**
     * 저장 전·후 활성 task 스냅샷에 실질적인 차이가 있으면 true.
     * 비교는 trackingId를 맵 키로만 쓰고, 엔티티의 trackingId 필드 값은 비교하지 않는다.
     */
    public boolean hasTaskChanges() {
        if (measureId == null) {
            return false;
        }
        Map<Integer, MeasureTask> oldT = oldTaskByTrackingId != null ? oldTaskByTrackingId : Map.of();
        Map<Integer, MeasureTask> newT = newTaskByTrackingId != null ? newTaskByTrackingId : Map.of();

        for (Integer tid : oldT.keySet()) {
            if (!newT.containsKey(tid)) {
                return true;
            }
        }
        for (Integer tid : newT.keySet()) {
            if (!oldT.containsKey(tid)) {
                return true;
            }
            if (taskTrackedFieldsDiffer(oldT.get(tid), newT.get(tid))) {
                return true;
            }
        }
        return false;
    }

    /** action·상태·계획/실적 일자·diff_end_day·remarks (trackingId 필드 제외) */
    private static boolean taskTrackedFieldsDiffer(MeasureTask o, MeasureTask n) {
        if (o == null || n == null) {
            return o != n;
        }
        return !Objects.equals(o.getAction(), n.getAction())
                || !Objects.equals(o.getTaskStatusCode(), n.getTaskStatusCode())
                || !Objects.equals(o.getStartDate(), n.getStartDate())
                || !Objects.equals(o.getEndDate(), n.getEndDate())
                || !Objects.equals(o.getPlanStartDate(), n.getPlanStartDate())
                || !Objects.equals(o.getPlanEndDate(), n.getPlanEndDate())
                || !Objects.equals(o.getDiffEndDay(), n.getDiffEndDay())
                || !Objects.equals(blankToNull(o.getRemarks()), blankToNull(n.getRemarks()));
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s;
    }
}

