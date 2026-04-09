package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeasureAnnualForecastRepository extends JpaRepository<MeasureAnnualForecast, Long> {

    @Modifying
    @Query("DELETE FROM MeasureAnnualForecast m WHERE m.nodeBusinessId = :nodeBusinessId AND m.captureForecastYear = :captureForecastYear AND m.captureForecastMonth = :captureForecastMonth AND m.targetYear = :targetYear")
    void deleteAllByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
            @Param("nodeBusinessId") Long nodeBusinessId,
            @Param("captureForecastYear") String captureForecastYear,
            @Param("captureForecastMonth") String captureForecastMonth,
            @Param("targetYear") String targetYear);

    boolean existsByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
            Long nodeBusinessId, String captureForecastYear, String captureForecastMonth, String targetYear);
}
