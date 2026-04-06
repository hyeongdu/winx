package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureAnnualForecastRepository extends JpaRepository<MeasureAnnualForecast, Long> {

    void deleteAllByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
            Long nodeBusinessId, String captureForecastYear, String captureForecastMonth, String targetYear);

    boolean existsByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
            Long nodeBusinessId, String captureForecastYear, String captureForecastMonth, String targetYear);
}
