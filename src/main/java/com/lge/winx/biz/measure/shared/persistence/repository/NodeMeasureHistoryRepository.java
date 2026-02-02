package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeMeasureHistoryRepository extends JpaRepository<NodeMeasureHistory, Long> {
}
