package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureTaskHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureTaskHistoryRepository extends JpaRepository<MeasureTaskHistory, Long> {
}
