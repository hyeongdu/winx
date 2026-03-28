package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.dto.AnnualPotentialDto;
import com.lge.winx.biz.measure.shared.persistence.entity.MeasurePotentialDetail;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasurePotentialDetailRepository extends JpaRepository<MeasurePotentialDetail, Long> {
    List<MeasurePotentialDetail> findByMeasurePotentialId(Long measurePotentialId);

    List<MeasurePotentialDetail> findByMeasurePotentialIdIn(List<Long> potentialIds);

    @Query("SELECT new com.lge.winx.biz.measure.shared.persistence.dto.AnnualPotentialDto(mp.nodeMeasureId, SUM(mpd.totalAmount)) " +
            "FROM MeasurePotentialDetail mpd " +
            "JOIN MeasurePotential mp ON mpd.measurePotentialId = mp.id " +
            "WHERE mp.nodeMeasureId IN :nodeMeasureIds AND mpd.year = :year AND mp.isActive = true " +
            "GROUP BY mp.nodeMeasureId")
    List<AnnualPotentialDto> sumTotalAmountByNodeMeasureIdsAndYear(
            @Param("nodeMeasureIds") List<Long> nodeMeasureIds,
            @Param("year") Integer year);
}
