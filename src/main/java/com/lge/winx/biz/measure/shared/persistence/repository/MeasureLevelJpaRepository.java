package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureLevel;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MeasureLevelJpaRepository extends JpaRepository<MeasureLevel, String> {

    List<MeasureLevel> findByIsActiveTrueOrderByCodeAsc();
}
