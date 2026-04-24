package com.lge.winx.biz.measure.nodemeasure.domain;

import java.util.Optional;

public class MeasureTaskTrackingPolicy {

    private MeasureTaskTrackingPolicy() {}

    /**
     * 전체(inactive 포함) task 중 최대 trackingId 기준으로 다음 신규 trackingId를 반환한다.
     * 기존 task가 없으면 1을 반환한다.
     */
    public static int nextTrackingId(Optional<Integer> currentMax) {
        return currentMax.orElse(0) + 1;
    }
}
