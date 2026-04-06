package com.lge.winx.biz.measure.shared.persistence.repository;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MeasureAnnualForecastRepository extends JpaRepository<MeasureAnnualForecast, Long> {

    boolean existsByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
            Long nodeBusinessId, String captureForecastYear, String captureForecastMonth, String targetYear);

    List<MeasureAnnualForecast> findAllByNodeBusinessIdAndCaptureForecastYearAndCaptureForecastMonthAndTargetYear(
            Long nodeBusinessId, String captureForecastYear, String captureForecastMonth, String targetYear);
}
