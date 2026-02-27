package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialPlanDetail;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasurePotentialPlanDetailRepository extends JpaRepository<MeasurePotentialPlanDetail, Long> {
    List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanId(Long measurePotentialPlanId);

    List<MeasurePotentialPlanDetail> findByMeasurePotentialPlanIdIn(List<Long> planIds);

    @Modifying
    @Query("delete from MeasurePotentialPlanDetail d where d.measurePotentialPlanId = :planId")
    void deleteByMeasurePotentialPlanId(@Param("planId") Long measurePotentialPlanId);
}
