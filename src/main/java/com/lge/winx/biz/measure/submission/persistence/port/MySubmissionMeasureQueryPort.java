package com.lge.winx.biz.measure.submission.persistence.port;

import java.util.List;
import java.util.Set;

public interface MySubmissionMeasureQueryPort {

    /**
     * 주어진 Measure ID 리스트를 대상으로 제출 이력이 있는 Measure ID Set 반환
     */
    Set<Long> findSubmittedMeasureIds(List<Long> measureIds);
}
