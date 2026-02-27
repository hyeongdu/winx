package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface MeasureSubmissionQueryPort {

    Optional<MeasureSubmission> findLatestByNodeMeasureId(Long nodeMeasureId);

    Optional<MeasureSubmission> findByNodeMeasureIdAndYearAndMonth(Long nodeMeasureId, Integer year, Integer month);

    /**
     * 주어진 measureId 목록 + 조회 연월(year, month)로 한 번의 쿼리로 Submission을 조회한다.
     * (nodeMeasureId, year, month) 유니크 제약으로 measureId당 최대 1건 보장.
     * key: nodeMeasureId, value: 해당 Submission
     * 해당 연월에 제출 이력이 없는 measureId는 Map에 포함되지 않는다.
     */
    Map<Long, MeasureSubmission> findCurrentMonthGroupedByNodeMeasureIds(List<Long> measureIds, Integer year,
            Integer month);
}
