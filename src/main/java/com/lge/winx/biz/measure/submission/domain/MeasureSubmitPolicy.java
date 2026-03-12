package com.lge.winx.biz.measure.submission.domain;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import java.time.LocalDateTime;

/**
 * 제출 가능 여부를 판단하는 도메인 정책
 * <p>
 * 제출 가능 조건:
 * 1. MeasureStatus가 START(Started) 상태
 * 2. MeasureLevel이 IL2 이상
 * 3. 현재 일시가 마감 일시(deadline + time) 이전
 */
public class MeasureSubmitPolicy {

    private MeasureSubmitPolicy() {}

    public static boolean canSubmit(NodeMeasure measure, DeadlineSetting setting) {
        if (setting == null || setting.getTime() == null) {
            return false;
        }
        if (!isStarted(measure)) {
            return false;
        }
        if (!isIl2OrAbove(measure)) {
            return false;
        }
        LocalDateTime deadlineDateTime = DeadlineDateResolver.resolve(setting).atTime(setting.getTime());
        return AppClock.nowDateTime().isBefore(deadlineDateTime);
    }

    private static boolean isStarted(NodeMeasure measure) {
        return ComMeasureStatusCode.START.getCode().equals(measure.getMeasureStatusCode());
    }

    private static boolean isIl2OrAbove(NodeMeasure measure) {
        return MeasureLevelCode.fromCode(measure.getMeasureLevelCode()).ordinal()
                >= MeasureLevelCode.IL2.ordinal();
    }
}
