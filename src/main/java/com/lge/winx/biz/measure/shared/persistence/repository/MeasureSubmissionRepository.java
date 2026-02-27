package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureSubmission;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasureSubmissionRepository extends JpaRepository<MeasureSubmission, Long> {

        @Query("SELECT s FROM MeasureSubmission s WHERE s.nodeMeasureId = :nodeMeasureId " +
                        "ORDER BY s.year DESC, s.month DESC LIMIT 1")
        Optional<MeasureSubmission> findLatestByNodeMeasureId(@Param("nodeMeasureId") Long nodeMeasureId);

        @Query("SELECT s FROM MeasureSubmission s WHERE s.nodeMeasureId = :nodeMeasureId " +
                        "AND s.year = :year AND s.month = :month")
        Optional<MeasureSubmission> findByNodeMeasureIdAndYearAndMonth(
                        @Param("nodeMeasureId") Long nodeMeasureId,
                        @Param("year") Integer year,
                        @Param("month") Integer month);

        List<MeasureSubmission> findByNodeMeasureIdInAndYearAndMonth(
                        List<Long> nodeMeasureIds, Integer year, Integer month);
}
