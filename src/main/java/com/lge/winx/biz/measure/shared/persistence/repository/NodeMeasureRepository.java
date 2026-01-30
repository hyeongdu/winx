package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeMeasureRepository extends JpaRepository<NodeMeasure, Long> {
    List<NodeMeasure> findByNodeInitiativeIdInAndIsActiveTrue(List<Long> nodeInitiativeIds);
}
