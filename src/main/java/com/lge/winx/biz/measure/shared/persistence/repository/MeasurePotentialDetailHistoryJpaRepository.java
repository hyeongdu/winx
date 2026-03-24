package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetailHistory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasurePotentialDetailHistoryJpaRepository extends JpaRepository<MeasurePotentialDetailHistory, Long> {

    List<MeasurePotentialDetailHistory> findByMeasurePotentialHistoryIdIn(List<Long> measurePotentialHistoryIds);

    List<MeasurePotentialDetailHistory> findByMeasurePotentialHistoryId(Long measurePotentialHistoryId);
}
