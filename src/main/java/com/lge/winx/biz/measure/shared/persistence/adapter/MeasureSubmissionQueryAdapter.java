package com.lge.winx.biz.measure.shared.persistence.adapter;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import com.lge.winx.biz.measure.shared.persistence.port.MeasureSubmissionQueryPort;
import com.lge.winx.biz.measure.shared.persistence.repository.MeasureSubmissionRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class MeasureSubmissionQueryAdapter implements MeasureSubmissionQueryPort {

    private final MeasureSubmissionRepository measureSubmissionRepository;

    @Override
    public Optional<MeasureSubmission> findLatestByNodeMeasureId(Long nodeMeasureId) {
        return measureSubmissionRepository.findLatestByNodeMeasureId(nodeMeasureId);
    }

    @Override
    public Optional<MeasureSubmission> findByNodeMeasureIdAndYearAndMonth(Long nodeMeasureId, Integer year,
            Integer month) {
        return measureSubmissionRepository.findByNodeMeasureIdAndYearAndMonth(nodeMeasureId, year, month);
    }

    /**
     * (nodeMeasureId, year, month) 유니크 제약으로 measureId당 최대 1건 보장.
     * → 단순 IN + year/month 필터 쿼리 1회로 충분, 정렬/그룹핑 불필요.
     */
    @Override
    public Map<Long, MeasureSubmission> findCurrentMonthGroupedByNodeMeasureIds(
            List<Long> measureIds, Integer year, Integer month) {

        if (measureIds == null || measureIds.isEmpty()) {
            return Map.of();
        }

        return measureSubmissionRepository
                .findByNodeMeasureIdInAndYearAndMonth(measureIds, year, month)
                .stream()
                .collect(Collectors.toMap(MeasureSubmission::getNodeMeasureId, s -> s));
    }
}
