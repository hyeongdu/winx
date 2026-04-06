package com.lge.winx.biz.measure.shared.persistence.port;

import com.lge.winx.biz.measure.shared.persistence.entity.MeasureAnnualForecast;
import java.util.List;

public interface MeasureAnnualForecastQueryPort {

    boolean existsByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
            Long businessId, String captureYear, String captureMonth, String targetYear);

    List<MeasureAnnualForecast> findAllByBusinessIdAndCaptureYearAndCaptureMonthAndTargetYear(
            Long businessId, String captureYear, String captureMonth, String targetYear);
}
