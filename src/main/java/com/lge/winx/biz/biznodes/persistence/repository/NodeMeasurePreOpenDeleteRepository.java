package com.lge.winx.biz.biznodes.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.NodeMeasure;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NodeMeasurePreOpenDeleteRepository extends JpaRepository<NodeMeasure, Long> {

    List<NodeMeasure> findByNodeInitiativeIdAndIsActiveTrue(Long initiativeId);
}
