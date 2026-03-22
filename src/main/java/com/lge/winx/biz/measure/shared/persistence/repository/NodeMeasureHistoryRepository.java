package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasureHistory;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeMeasureHistoryRepository extends JpaRepository<NodeMeasureHistory, Long> {

    Optional<NodeMeasureHistory> findTopByNodeMeasureIdOrderByVersionDesc(Long nodeMeasureId);

    boolean existsByNodeMeasureIdAndMeasureLevelCodeAndMeasureChangeTypeCode(
            Long nodeMeasureId, String measureLevelCode, String measureChangeTypeCode);
}
