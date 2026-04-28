package com.lge.winx.biz.measure.submission.domain;

import com.lge.winx.biz.freezing.persistence.entity.DeadlineSetting;
import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import com.lge.winx.common.enums.ComMeasureStatusCode;
import com.lge.winx.common.enums.MeasureLevelCode;
import com.lge.winx.shared.AppClock;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDateTime;

/**
 * 제출 가능 여부를 판단하는 도메인 정책
 * <p>
 * 제출 가능 조건:
 * 1. MeasureStatus가 START(Started) 상태
 * 2. MeasureLevel이 IL2 이상
 * 3. 현재 일시가 마감 일시(deadline + time) 이전
 */
@Slf4j
public class MeasureSubmitPolicy {

    private MeasureSubmitPolicy() {}

    public static boolean canSubmit(NodeMeasure measure, DeadlineSetting setting) {
        return canSubmit(measure.getMeasureStatusCode(), measure.getMeasureLevelCode(), setting);
    }

    public static boolean canSubmit(String measureStatusCode, String measureLevelCode, DeadlineSetting setting) {
        if (!ComMeasureStatusCode.START.getCode().equals(measureStatusCode)) {
            return false;
        }
        if (MeasureLevelCode.fromCode(measureLevelCode).ordinal() < MeasureLevelCode.IL2.ordinal()) {
            return false;
        }
        LocalDateTime deadlineDateTime = DeadlineDateResolver.resolve(setting);
        return AppClock.nowDateTime().isBefore(deadlineDateTime);
    }
}
