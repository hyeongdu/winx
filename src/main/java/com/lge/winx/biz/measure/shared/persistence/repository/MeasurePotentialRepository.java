package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotential;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasurePotentialRepository extends JpaRepository<MeasurePotential, Long> {
    List<MeasurePotential> findByNodeMeasureIdAndIsActiveTrue(Long nodeMeasureId);
}
