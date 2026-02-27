package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasurePotentialDetailRepository extends JpaRepository<MeasurePotentialDetail, Long> {
    List<MeasurePotentialDetail> findByMeasurePotentialId(Long measurePotentialId);

    List<MeasurePotentialDetail> findByMeasurePotentialIdIn(List<Long> potentialIds);
}
